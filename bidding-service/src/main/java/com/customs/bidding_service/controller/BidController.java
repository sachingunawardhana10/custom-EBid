
package com.customs.bidding_service.controller;

import com.customs.bidding_service.dto.BidRequest;
import com.customs.bidding_service.dto.BidResponse;
import com.customs.bidding_service.entity.Bid;
import com.customs.bidding_service.entity.BidStatus;
import com.customs.bidding_service.repository.BidRepository;
import com.customs.bidding_service.service.AutoBiddingEngineService;
import com.customs.bidding_service.service.CurrentBidCacheService;

import jakarta.persistence.EntityManager;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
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

    public BidController(
            BidRepository bidRepository,
            EntityManager entityManager,
            AutoBiddingEngineService autoBiddingEngineService,
            CurrentBidCacheService currentBidCacheService) {

        this.bidRepository = bidRepository;
        this.entityManager = entityManager;
        this.autoBiddingEngineService = autoBiddingEngineService;
        this.currentBidCacheService = currentBidCacheService;
    }

    // POST: Place a new bid with idempotency protection
    @PostMapping
    @Transactional
    public ResponseEntity<?> placeBid(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestBody BidRequest request) {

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

        // Lock this auction until the transaction finishes
        entityManager.createNativeQuery(
                "SELECT pg_advisory_xact_lock(hashtext(?1))"
        )
        .setParameter(1, request.auctionId().toString())
        .getResultList();

        // Check whether this request was already processed
        Optional<Bid> existingBid =
                bidRepository.findByAuctionIdAndIdempotencyKey(
                        request.auctionId(),
                        idempotencyKey
                );

        if (existingBid.isPresent()) {

            Bid previousBid = existingBid.get();

            if (!previousBid.getBidderId().equals(request.bidderId())
                    || previousBid.getAmount().compareTo(request.amount()) != 0) {

                return ResponseEntity.badRequest()
                        .body("This Idempotency-Key has already been used for a different bid.");
            }

            // Refresh Redis even when this is a duplicate request
            scheduleCacheRefresh(request.auctionId());

            return ResponseEntity.ok(
                    BidResponse.fromEntity(previousBid)
            );
        }

        // Find the highest valid bid for this auction
        Optional<Bid> highestBid =
                bidRepository.findTopByAuctionIdAndStatusOrderByAmountDesc(
                        request.auctionId(),
                        BidStatus.VALID
                );

        if (highestBid.isPresent()
                && request.amount().compareTo(
                        highestBid.get().getAmount()) <= 0) {

            return ResponseEntity.badRequest().body(
                    "Bid must be higher than the current highest bid: "
                            + highestBid.get().getAmount()
            );
        }

        // Create and save the normal bid
        Bid bid = new Bid();
        bid.setAuctionId(request.auctionId());
        bid.setBidderId(request.bidderId());
        bid.setAmount(request.amount());
        bid.setIdempotencyKey(idempotencyKey);

        Bid savedBid = bidRepository.save(bid);

        // Trigger the automatic bidding engine
        autoBiddingEngineService.processAutomaticBids(
                request.auctionId()
        );

        // Refresh Redis only after the PostgreSQL transaction commits
        scheduleCacheRefresh(request.auctionId());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BidResponse.fromEntity(savedBid));
    }

    // Schedule Redis cache refresh after PostgreSQL transaction commits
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

    // GET: Retrieve all bids
    @GetMapping
    public ResponseEntity<List<BidResponse>> getAllBids() {

        List<BidResponse> responses = bidRepository.findAll()
                .stream()
                .map(BidResponse::fromEntity)
                .toList();

        return ResponseEntity.ok(responses);
    }

    // GET: Retrieve bids by auction ID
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
