
package com.customs.bidding_service.service;

import com.customs.bidding_service.client.AuctionServiceClient;
import com.customs.bidding_service.entity.AuctionResult;
import com.customs.bidding_service.entity.Bid;
import com.customs.bidding_service.entity.BidStatus;
import com.customs.bidding_service.repository.AuctionResultRepository;
import com.customs.bidding_service.repository.BidRepository;

import jakarta.persistence.EntityManager;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

import java.util.Optional;
import java.util.UUID;

@Service
public class WinnerDeterminationService {

    private final AuctionResultRepository auctionResultRepository;
    private final BidRepository bidRepository;
    private final AuctionServiceClient auctionServiceClient;
    private final EntityManager entityManager;

    public WinnerDeterminationService(
            AuctionResultRepository auctionResultRepository,
            BidRepository bidRepository,
            AuctionServiceClient auctionServiceClient,
            EntityManager entityManager
    ) {
        this.auctionResultRepository = auctionResultRepository;
        this.bidRepository = bidRepository;
        this.auctionServiceClient = auctionServiceClient;
        this.entityManager = entityManager;
    }

    @Transactional
    public AuctionResult determineWinner(UUID auctionId) {

        // 1. Validate auction ID.
        if (auctionId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Auction ID is required."
            );
        }

        // 2. Lock this auction using the same lock as BidController.
        entityManager.createNativeQuery(
                "SELECT pg_advisory_xact_lock(hashtext(?1))"
        )
        .setParameter(1, auctionId.toString())
        .getResultList();

        // 3. Return an existing result if already determined.
        Optional<AuctionResult> existingResult =
                auctionResultRepository.findByAuctionId(auctionId);

        if (existingResult.isPresent()) {
            return existingResult.get();
        }

        // 4. Verify auction status using Auction Service.
        AuctionServiceClient.AuctionDetails auction;

        try {
            auction = auctionServiceClient.getAuctionDetails(auctionId);

        } catch (HttpClientErrorException.NotFound exception) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Auction was not found."
            );

        } catch (RestClientException exception) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Unable to retrieve auction details."
            );
        }

        if (auction == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Auction was not found."
            );
        }

        // 5. Winner can only be determined after auction has ended.
        if (!"ENDED".equalsIgnoreCase(auction.status())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Winner can only be determined after the auction has ended."
            );
        }

        // 6. Find the highest valid bid.
        Optional<Bid> highestBid =
                bidRepository.findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                        auctionId,
                        BidStatus.VALID
                );

        if (highestBid.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No valid bids were found for this auction."
            );
        }

        Bid winningBid = highestBid.get();

        // 7. Create the final auction result.
        AuctionResult result = new AuctionResult();

        result.setAuctionId(auctionId);
        result.setWinnerId(winningBid.getBidderId());
        result.setWinningBidId(winningBid.getId());
        result.setWinningAmount(winningBid.getAmount());

        // 8. Save the result in PostgreSQL.
        return auctionResultRepository.save(result);
    }
}
