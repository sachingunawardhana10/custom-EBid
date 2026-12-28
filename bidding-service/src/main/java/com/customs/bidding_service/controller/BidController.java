
package com.customs.bidding_service.controller;

import com.customs.bidding_service.client.AuctionServiceClient;
import com.customs.bidding_service.dto.BidRequest;
import com.customs.bidding_service.dto.BidResponse;
import com.customs.bidding_service.entity.Bid;
import com.customs.bidding_service.entity.BidStatus;
import com.customs.bidding_service.repository.BidRepository;
import com.customs.bidding_service.security.JwtTokenService;
import com.customs.bidding_service.service.AutoBiddingEngineService;
import com.customs.bidding_service.service.CurrentBidCacheService;

import jakarta.persistence.EntityManager;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/bids")
public class BidController {

    private final BidRepository bidRepository;
    private final EntityManager entityManager;
    private final AutoBiddingEngineService autoBiddingEngineService;
    private final CurrentBidCacheService currentBidCacheService;
    private final AuctionServiceClient auctionServiceClient;

    public BidController(
            BidRepository bidRepository,
            EntityManager entityManager,
            AutoBiddingEngineService autoBiddingEngineService,
            CurrentBidCacheService currentBidCacheService,
            AuctionServiceClient auctionServiceClient) {

        this.bidRepository = bidRepository;
        this.entityManager = entityManager;
        this.autoBiddingEngineService = autoBiddingEngineService;
        this.currentBidCacheService = currentBidCacheService;
        this.auctionServiceClient = auctionServiceClient;
    }

    // POST: Place a new bid using the authenticated bidder identity.
    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_BIDDER')")
    @Transactional
    public ResponseEntity<?> placeBid(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestBody BidRequest request,
            @AuthenticationPrincipal
            JwtTokenService.AuthenticatedUser authenticatedUser) {

        // 1. Validate authenticated identity.
        if (authenticatedUser == null
                || authenticatedUser.userId() == null) {

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Authenticated bidder identity is required.");
        }

        UUID authenticatedBidderId = authenticatedUser.userId();

        // 2. Validate incoming request.
        if (request == null
                || request.auctionId() == null
                || request.bidderId() == null
                || request.amount() == null
                || request.amount().compareTo(BigDecimal.ZERO) <= 0
                || idempotencyKey == null
                || idempotencyKey.isBlank()
                || idempotencyKey.length() > 100) {

            return ResponseEntity.badRequest()
                    .body("Valid auction ID, bidder ID, positive amount and Idempotency-Key are required.");
        }

        // 3. Prevent submitting a bid for another user.
        if (!authenticatedBidderId.equals(request.bidderId())) {

            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("You cannot place a bid for another user.");
        }

        UUID auctionId = request.auctionId();

        // 4. Lock this auction until the transaction finishes.
        entityManager.createNativeQuery(
                "SELECT pg_advisory_xact_lock(hashtext(?1))"
        )
        .setParameter(1, auctionId.toString())
        .getResultList();

        // 5. Check whether this request was already processed.
        Optional<Bid> existingBid =
                bidRepository.findByAuctionIdAndIdempotencyKey(
                        auctionId,
                        idempotencyKey
                );

        if (existingBid.isPresent()) {

            Bid previousBid = existingBid.get();

            if (!previousBid.getBidderId().equals(authenticatedBidderId)
                    || previousBid.getAmount().compareTo(request.amount()) != 0) {

                return ResponseEntity.badRequest()
                        .body("This Idempotency-Key has already been used for a different bid.");
            }

            scheduleCacheRefresh(auctionId);

            return ResponseEntity.ok(
                    BidResponse.fromEntity(previousBid)
            );
        }

        // 6. Retrieve auction details from Auction Service.
        AuctionServiceClient.AuctionDetails auction;

        try {

            auction = auctionServiceClient.getAuctionDetails(auctionId);

        } catch (HttpClientErrorException.NotFound exception) {

            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Auction not found.");

        } catch (Exception exception) {

            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("Unable to retrieve auction details. Please try again later.");
        }

        // 7. Check whether auction exists.
        if (auction == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Auction not found.");
        }

        // 8. Check auction status.
        if (!"ACTIVE".equalsIgnoreCase(auction.status())) {
            return ResponseEntity.badRequest()
                    .body("Bidding is not allowed because the auction is not ACTIVE.");
        }

        // 9. Check auction start and end times.
        Instant currentTime = Instant.now();

        if (auction.startTime() == null || auction.endTime() == null) {
            return ResponseEntity.badRequest()
                    .body("Auction start time or end time is missing.");
        }

        if (currentTime.isBefore(auction.startTime())) {
            return ResponseEntity.badRequest()
                    .body("Bidding has not started yet.");
        }

        if (!currentTime.isBefore(auction.endTime())) {
            return ResponseEntity.badRequest()
                    .body("The auction bidding period has ended.");
        }

        // 10. Validate auction pricing configuration.
        if (auction.startingPrice() == null
                || auction.startingPrice().compareTo(BigDecimal.ZERO) < 0
                || auction.minimumIncrement() == null
                || auction.minimumIncrement().compareTo(BigDecimal.ZERO) <= 0) {

            return ResponseEntity.badRequest()
                    .body("Invalid auction pricing configuration.");
        }

        // 11. Find the highest valid bid for this auction.
        Optional<Bid> highestBid =
                bidRepository.findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                        auctionId,
                        BidStatus.VALID
                );

        // 12. Calculate minimum allowed bid amount.
        BigDecimal minimumAllowedAmount;

        if (highestBid.isPresent()) {

            minimumAllowedAmount = highestBid.get()
                    .getAmount()
                    .add(auction.minimumIncrement());

        } else {

            minimumAllowedAmount = auction.startingPrice();
        }

        // 13. Reject bids below the minimum allowed amount.
        if (request.amount().compareTo(minimumAllowedAmount) < 0) {

            return ResponseEntity.badRequest().body(
                    "Bid amount must be at least "
                            + minimumAllowedAmount
            );
        }

        // 14. Create and save the bid using authenticated user ID.
        Bid bid = new Bid();
        bid.setAuctionId(auctionId);
        bid.setBidderId(authenticatedBidderId);
        bid.setAmount(request.amount());
        bid.setIdempotencyKey(idempotencyKey);

        Bid savedBid = bidRepository.save(bid);

        // 15. Trigger automatic bidding engine.
        autoBiddingEngineService.processAutomaticBids(auctionId);

        // 16. Refresh Redis after PostgreSQL transaction commits.
        scheduleCacheRefresh(auctionId);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BidResponse.fromEntity(savedBid));
    }

    // Schedule Redis cache refresh after transaction commits.
    private void scheduleCacheRefresh(UUID auctionId) {

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCommit() {
                        currentBidCacheService.refreshCache(auctionId);
                    }
                }
        );
    }

    // GET: Retrieve all bids.
    @GetMapping
    public ResponseEntity<List<BidResponse>> getAllBids() {

        List<BidResponse> responses = bidRepository.findAll()
                .stream()
                .map(BidResponse::fromEntity)
                .toList();

        return ResponseEntity.ok(responses);
    }

    // GET: Retrieve bids by auction ID.
    @GetMapping("/auction/{auctionId}")
    public ResponseEntity<List<BidResponse>> getBidsByAuction(
            @PathVariable UUID auctionId) {

        List<BidResponse> responses =
                bidRepository.findByAuctionId(auctionId)
                        .stream()
                        .map(BidResponse::fromEntity)
                        .toList();

        return ResponseEntity.ok(responses);
    }
}
