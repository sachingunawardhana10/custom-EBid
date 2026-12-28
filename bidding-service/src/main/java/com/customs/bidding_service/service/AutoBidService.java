
package com.customs.bidding_service.service;

import com.customs.bidding_service.dto.AutoBidRequest;
import com.customs.bidding_service.entity.AutoBid;
import com.customs.bidding_service.entity.AutoBidStatus;
import com.customs.bidding_service.repository.AutoBidRepository;

import jakarta.persistence.EntityManager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class AutoBidService {

    private static final Logger logger =
            LoggerFactory.getLogger(AutoBidService.class);

    private final AutoBidRepository autoBidRepository;
    private final AutoBiddingEngineService autoBiddingEngineService;
    private final CurrentBidCacheService currentBidCacheService;
    private final EntityManager entityManager;
    private final TransactionTemplate newTransactionTemplate;

    public AutoBidService(
            AutoBidRepository autoBidRepository,
            AutoBiddingEngineService autoBiddingEngineService,
            CurrentBidCacheService currentBidCacheService,
            PlatformTransactionManager transactionManager,
            EntityManager entityManager) {

        this.autoBidRepository = autoBidRepository;
        this.autoBiddingEngineService = autoBiddingEngineService;
        this.currentBidCacheService = currentBidCacheService;
        this.entityManager = entityManager;

        this.newTransactionTemplate =
                new TransactionTemplate(transactionManager);

        this.newTransactionTemplate.setPropagationBehavior(
                TransactionDefinition.PROPAGATION_REQUIRES_NEW
        );
    }

    @Transactional
    public AutoBid createOrUpdateAutoBid(
            AutoBidRequest request,
            UUID authenticatedBidderId) {

        if (authenticatedBidderId == null) {
            throw new SecurityException(
                    "Authenticated bidder ID is required."
            );
        }

        if (request == null
                || request.auctionId() == null
                || request.bidderId() == null
                || request.maximumAmount() == null
                || request.maximumAmount().compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "Auction ID, bidder ID and a positive maximum amount are required."
            );
        }

        // Prevent a user from submitting another bidder's ID.
        if (!authenticatedBidderId.equals(request.bidderId())) {
            throw new SecurityException(
                    "You cannot create an automatic bid for another user."
            );
        }

        // Always use the authenticated user's ID.
        AutoBid autoBid = autoBidRepository
                .findByAuctionIdAndBidderId(
                        request.auctionId(),
                        authenticatedBidderId
                )
                .orElseGet(AutoBid::new);

        autoBid.setAuctionId(request.auctionId());
        autoBid.setBidderId(authenticatedBidderId);
        autoBid.setMaximumAmount(request.maximumAmount());
        autoBid.setStatus(AutoBidStatus.ACTIVE);

        AutoBid savedAutoBid = autoBidRepository.save(autoBid);

        scheduleAutomaticBidding(request.auctionId());

        return savedAutoBid;
    }

    private void scheduleAutomaticBidding(UUID auctionId) {

        if (TransactionSynchronizationManager.isSynchronizationActive()) {

            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {

                        @Override
                        public void afterCommit() {
                            processAutomaticBiddingAfterCommit(auctionId);
                        }
                    }
            );

        } else {
            // Fallback for direct unit-test invocation without a Spring transaction.
            autoBiddingEngineService.processAutomaticBids(auctionId);

            currentBidCacheService.refreshCache(auctionId);
        }
    }

    private void processAutomaticBiddingAfterCommit(UUID auctionId) {

        try {

            newTransactionTemplate.execute(status -> {

                autoBiddingEngineService.processAutomaticBids(auctionId);

                return null;
            });

            // Refresh only after the automatic bidding transaction commits.
            currentBidCacheService.refreshCache(auctionId);

        } catch (RuntimeException exception) {

            logger.error(
                    "Automatic bidding failed after AutoBid configuration was committed. Auction ID: {}",
                    auctionId,
                    exception
            );
        }
    }

    @Transactional
    public void cancelAutoBid(
            UUID autoBidId,
            UUID authenticatedBidderId) {

        if (autoBidId == null || authenticatedBidderId == null) {
            throw new IllegalArgumentException(
                    "Auto-bid ID and authenticated bidder ID are required."
            );
        }

        // Find the configuration only if it belongs to this authenticated bidder.
        AutoBid autoBid = autoBidRepository
                .findByIdAndBidderId(autoBidId, authenticatedBidderId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Automatic bid configuration not found."
                ));

        UUID auctionId = autoBid.getAuctionId();

        if (auctionId == null) {
            throw new IllegalStateException(
                    "Automatic bid configuration has no auction ID."
            );
        }

        // Use the same auction-level lock as the automatic bidding engine.
        entityManager.createNativeQuery(
                "SELECT pg_advisory_xact_lock(hashtext(?1))")
                .setParameter(1, auctionId.toString())
                .getResultList();

        // Reload the latest database state after acquiring the lock.
        entityManager.refresh(autoBid);

        // Verify ownership again after acquiring the lock.
        if (!authenticatedBidderId.equals(autoBid.getBidderId())) {
            throw new SecurityException(
                    "You are not allowed to cancel this automatic bid."
            );
        }

        // Do not change an already exhausted or cancelled configuration.
        if (autoBid.getStatus() == AutoBidStatus.CANCELLED
                || autoBid.getStatus() == AutoBidStatus.EXHAUSTED) {
            return;
        }

        autoBid.setStatus(AutoBidStatus.CANCELLED);

        autoBidRepository.save(autoBid);
    }
}
