package com.customs.bidding_service.service;

import com.customs.bidding_service.client.AuctionServiceClient;
import com.customs.bidding_service.entity.AutoBid;
import com.customs.bidding_service.entity.AutoBidStatus;
import com.customs.bidding_service.entity.Bid;
import com.customs.bidding_service.entity.BidStatus;
import com.customs.bidding_service.entity.BidType;
import com.customs.bidding_service.repository.AutoBidRepository;
import com.customs.bidding_service.repository.BidRepository;

import jakarta.persistence.EntityManager;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class AutoBiddingEngineService {

    private final AutoBidRepository autoBidRepository;
    private final BidRepository bidRepository;
    private final AuctionServiceClient auctionServiceClient;
    private final EntityManager entityManager;

    public AutoBiddingEngineService(
            AutoBidRepository autoBidRepository,
            BidRepository bidRepository,
            AuctionServiceClient auctionServiceClient,
            EntityManager entityManager) {

        this.autoBidRepository = autoBidRepository;
        this.bidRepository = bidRepository;
        this.auctionServiceClient = auctionServiceClient;
        this.entityManager = entityManager;
    }

    @Transactional
    public void processAutomaticBids(UUID auctionId) {

        if (auctionId == null) {
            throw new IllegalArgumentException(
                    "Auction ID is required.");
        }

        // 1. Acquire auction-level database lock.
        entityManager.createNativeQuery(
                "SELECT pg_advisory_xact_lock(hashtext(?1))")
                .setParameter(1, auctionId.toString())
                .getResultList();

        // 2. Retrieve auction details.
        AuctionServiceClient.AuctionDetails auction =
                auctionServiceClient.getAuctionDetails(auctionId);

        if (auction == null) {
            throw new IllegalStateException(
                    "Auction details are unavailable.");
        }

        // Only process automatic bids for active auctions.
        if (!"ACTIVE".equalsIgnoreCase(auction.status())) {
            return;
        }

        // 3. Validate auction time window.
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
                    "Auction starting price must be valid.");
        }

        if (increment == null
                || increment.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException(
                    "Auction minimum increment must be positive.");
        }

        // 4. Find current highest valid bid.
        Bid highestBid = bidRepository
                .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                        auctionId,
                        BidStatus.VALID)
                .orElse(null);

        // 5. Retrieve active automatic bidding configurations.
        List<AutoBid> activeAutoBids =
                autoBidRepository.findByAuctionIdAndStatus(
                        auctionId,
                        AutoBidStatus.ACTIVE);

        if (activeAutoBids.isEmpty()) {
            return;
        }

        // Validate maximum amounts.
        for (AutoBid autoBid : activeAutoBids) {

            if (autoBid.getMaximumAmount() == null) {
                throw new IllegalStateException(
                        "Active automatic bid has no maximum amount.");
            }
        }

        // Keep a snapshot of originally active configurations.
        List<AutoBid> allAutoBids =
                new ArrayList<>(activeAutoBids);

        // Highest maximum first.
        // Equal maximums: earlier configurations get priority.
        // Equal creation times: smaller ID gets priority.
        sortAutoBids(activeAutoBids);

        // 6. If no bid exists, start at the auction starting price.
        if (highestBid == null) {

            AutoBid firstBidder = activeAutoBids.get(0);

            if (startingPrice.compareTo(
                    firstBidder.getMaximumAmount()) > 0) {

                // No active bidder can afford the starting price.
                // Exhaust all active configurations.
                for (AutoBid autoBid : activeAutoBids) {

                    if (autoBid.getStatus() == AutoBidStatus.ACTIVE) {

                        autoBid.setStatus(AutoBidStatus.EXHAUSTED);
                        autoBidRepository.save(autoBid);
                    }
                }

                return;
            }

            highestBid = saveAutomaticBid(
                    auctionId,
                    firstBidder,
                    startingPrice);
        }

        // 7. Continue automatic competition.
        while (true) {

            BigDecimal nextAmount =
                    highestBid.getAmount().add(increment);

            AutoBid currentLeader = findAutoBidByBidder(
                    activeAutoBids,
                    highestBid.getBidderId());

            // Current highest bid belongs to a normal bidder.
            if (currentLeader == null) {

                UUID highestBidderId = highestBid.getBidderId();

                AutoBid nextBidder = activeAutoBids.stream()
                        .filter(autoBid ->
                                autoBid.getStatus() == AutoBidStatus.ACTIVE)
                        .filter(autoBid ->
                                !autoBid.getBidderId().equals(highestBidderId))
                        .filter(autoBid ->
                                autoBid.getMaximumAmount()
                                        .compareTo(nextAmount) >= 0)
                        .findFirst()
                        .orElse(null);

                if (nextBidder == null) {

                    markExhaustedBelow(
                            activeAutoBids,
                            nextAmount);

                    return;
                }

                highestBid = saveAutomaticBid(
                        auctionId,
                        nextBidder,
                        nextAmount);

                continue;
            }

            // Find the strongest competing active bidder.
            UUID currentLeaderId = currentLeader.getBidderId();

            AutoBid challenger = activeAutoBids.stream()
                    .filter(autoBid ->
                            autoBid.getStatus() == AutoBidStatus.ACTIVE)
                    .filter(autoBid ->
                            !autoBid.getBidderId().equals(currentLeaderId))
                    .filter(autoBid ->
                            autoBid.getMaximumAmount()
                                    .compareTo(nextAmount) >= 0)
                    .findFirst()
                    .orElse(null);

            // A competitor can still place another bid.
            if (challenger != null) {

                highestBid = saveAutomaticBid(
                        auctionId,
                        challenger,
                        nextAmount);

                continue;
            }

            // No competitor can place the next bid.
            // Exhaust competing bidders whose maximum is
            // below the next required bid.
            for (AutoBid autoBid : activeAutoBids) {

                if (autoBid.getStatus() == AutoBidStatus.ACTIVE
                        && !autoBid.getBidderId().equals(currentLeaderId)
                        && autoBid.getMaximumAmount()
                                .compareTo(nextAmount) < 0) {

                    autoBid.setStatus(AutoBidStatus.EXHAUSTED);
                    autoBidRepository.save(autoBid);
                }
            }

            // Find the highest competing maximum.
            BigDecimal competingMaximum = allAutoBids.stream()
                    .filter(autoBid ->
                            !autoBid.getBidderId().equals(currentLeaderId))
                    .map(AutoBid::getMaximumAmount)
                    .filter(amount -> amount != null)
                    .max(BigDecimal::compareTo)
                    .orElse(BigDecimal.ZERO);

            // Calculate the smallest valid bid that exceeds
            // the competing maximum while following the auction increment.
            BigDecimal finalCompetitiveAmount;

            if (competingMaximum.compareTo(startingPrice) < 0) {

                finalCompetitiveAmount = startingPrice;

            } else {

                BigDecimal incrementsRequired = competingMaximum
                        .subtract(startingPrice)
                        .divideToIntegralValue(increment)
                        .add(BigDecimal.ONE);

                finalCompetitiveAmount = startingPrice.add(
                        incrementsRequired.multiply(increment));
            }

            // Place another bid only when it is higher than
            // the current highest bid and within the leader's maximum.
            if (finalCompetitiveAmount.compareTo(
                    highestBid.getAmount()) > 0
                    && finalCompetitiveAmount.compareTo(
                            currentLeader.getMaximumAmount()) <= 0) {

                saveAutomaticBid(
                        auctionId,
                        currentLeader,
                        finalCompetitiveAmount);
            }

            return;
        }
    }

    /**
     * Sort automatic bidders by:
     * 1. Maximum amount descending.
     * 2. Creation time ascending.
     * 3. ID ascending.
     */
    private void sortAutoBids(List<AutoBid> autoBids) {

        autoBids.sort(
                Comparator.comparing(
                        AutoBid::getMaximumAmount)
                        .reversed()
                        .thenComparing(
                                AutoBid::getCreatedAt,
                                Comparator.nullsLast(
                                        Comparator.naturalOrder()))
                        .thenComparing(
                                AutoBid::getId,
                                Comparator.nullsLast(
                                        Comparator.naturalOrder()))
        );
    }

    /**
     * Find an automatic bidding configuration
     * belonging to the specified bidder.
     */
    private AutoBid findAutoBidByBidder(
            List<AutoBid> autoBids,
            UUID bidderId) {

        return autoBids.stream()
                .filter(autoBid ->
                        autoBid.getBidderId().equals(bidderId))
                .findFirst()
                .orElse(null);
    }

    /**
     * Save an automatic bid.
     */
    private Bid saveAutomaticBid(
            UUID auctionId,
            AutoBid autoBid,
            BigDecimal amount) {

        Bid bid = new Bid();

        bid.setAuctionId(auctionId);
        bid.setBidderId(autoBid.getBidderId());
        bid.setAmount(amount);
        bid.setBidType(BidType.AUTOMATIC);
        bid.setStatus(BidStatus.VALID);
        bid.setIdempotencyKey(null);

        Bid savedBid = bidRepository.save(bid);

        return savedBid != null ? savedBid : bid;
    }

    /**
     * Mark active automatic bidders as EXHAUSTED
     * when their maximum is below the specified amount.
     */
    private void markExhaustedBelow(
            List<AutoBid> autoBids,
            BigDecimal amount) {

        for (AutoBid autoBid : autoBids) {

            if (autoBid.getStatus() != AutoBidStatus.ACTIVE) {
                continue;
            }

            if (autoBid.getMaximumAmount()
                    .compareTo(amount) < 0) {

                autoBid.setStatus(AutoBidStatus.EXHAUSTED);
                autoBidRepository.save(autoBid);
            }
        }
    }
}
