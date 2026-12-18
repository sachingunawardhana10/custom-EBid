
package com.customs.bidding_service.service;

import com.customs.bidding_service.client.AuctionServiceClient;
import com.customs.bidding_service.entity.AutoBid;
import com.customs.bidding_service.entity.AutoBidStatus;
import com.customs.bidding_service.entity.Bid;
import com.customs.bidding_service.entity.BidStatus;
import com.customs.bidding_service.entity.BidType;
import com.customs.bidding_service.repository.AutoBidRepository;
import com.customs.bidding_service.repository.BidRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class AutoBiddingEngineService {

    private final AutoBidRepository autoBidRepository;
    private final BidRepository bidRepository;
    private final AuctionServiceClient auctionServiceClient;

    public AutoBiddingEngineService(
            AutoBidRepository autoBidRepository,
            BidRepository bidRepository,
            AuctionServiceClient auctionServiceClient) {

        this.autoBidRepository = autoBidRepository;
        this.bidRepository = bidRepository;
        this.auctionServiceClient = auctionServiceClient;
    }

    @Transactional
    public void processAutomaticBids(UUID auctionId) {

        if (auctionId == null) {
            throw new IllegalArgumentException("Auction ID is required.");
        }

        // Get auction details from Auction Service
        AuctionServiceClient.AuctionDetails auction =
                auctionServiceClient.getAuctionDetails(auctionId);

        if (auction == null
                || !"ACTIVE".equalsIgnoreCase(auction.status())) {
            return;
        }

        // Validate auction start and end times
        Instant now = Instant.now();

        if (auction.startTime() == null
                || auction.endTime() == null
                || now.isBefore(auction.startTime())
                || !now.isBefore(auction.endTime())) {
            return;
        }

        BigDecimal startingPrice = auction.startingPrice();
        BigDecimal increment = auction.minimumIncrement();

        if (startingPrice == null
                || startingPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalStateException(
                    "Auction starting price must be valid."
            );
        }

        if (increment == null
                || increment.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException(
                    "Auction minimum increment must be positive."
            );
        }

        // Find current highest valid bid
        Bid highestBid = bidRepository
                .findTopByAuctionIdAndStatusOrderByAmountDesc(
                        auctionId,
                        BidStatus.VALID
                )
                .orElse(null);

        // Get active automatic bidding configurations
        List<AutoBid> activeAutoBids =
                autoBidRepository.findByAuctionIdAndStatus(
                        auctionId,
                        AutoBidStatus.ACTIVE
                );

        if (activeAutoBids.isEmpty()) {
            return;
        }

        // Highest maximum first.
        // If maximum amounts are equal, the earlier AutoBid wins.
        activeAutoBids.sort(
                Comparator.comparing(AutoBid::getMaximumAmount)
                        .reversed()
                        .thenComparing(
                                AutoBid::getCreatedAt,
                                Comparator.nullsLast(
                                        Comparator.naturalOrder()
                                )
                        )
        );

        AutoBid leadingAutoBid = activeAutoBids.get(0);

        // Do not allow a bidder to bid against their own highest bid.
        if (highestBid != null
                && highestBid.getBidderId().equals(
                        leadingAutoBid.getBidderId())) {
            return;
        }

        BigDecimal nextBidAmount;

        if (highestBid == null) {

            // First automatic bid starts at the auction starting price.
            nextBidAmount = startingPrice;

        } else {

            // Find the highest maximum belonging to another bidder.
            BigDecimal secondHighestMaximum = BigDecimal.ZERO;

            for (AutoBid autoBid : activeAutoBids) {
                if (!autoBid.getBidderId().equals(
                        leadingAutoBid.getBidderId())) {

                    secondHighestMaximum = autoBid.getMaximumAmount();
                    break;
                }
            }

            // Calculate the next automatic bid.
            BigDecimal competingAmount =
                    highestBid.getAmount().max(secondHighestMaximum);

            nextBidAmount = competingAmount.add(increment);
        }

        // Do not exceed the leading bidder's private maximum.
        if (nextBidAmount.compareTo(
                leadingAutoBid.getMaximumAmount()) > 0) {
            return;
        }

        // Create automatic bid
        Bid automaticBid = new Bid();

        automaticBid.setAuctionId(auctionId);
        automaticBid.setBidderId(leadingAutoBid.getBidderId());
        automaticBid.setAmount(nextBidAmount);
        automaticBid.setBidType(BidType.AUTOMATIC);
        automaticBid.setStatus(BidStatus.VALID);
        automaticBid.setIdempotencyKey(null);

        bidRepository.save(automaticBid);
    }
}
