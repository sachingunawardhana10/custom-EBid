
package com.customs.bidding_service.service;

import com.customs.bidding_service.entity.AutoBidStatus;
import com.customs.bidding_service.repository.AutoBidRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class AutoBidRecoveryService {

    private static final Logger logger =
            LoggerFactory.getLogger(AutoBidRecoveryService.class);

    private final AutoBidRepository autoBidRepository;
    private final AutoBiddingEngineService autoBiddingEngineService;
    private final CurrentBidCacheService currentBidCacheService;

    public AutoBidRecoveryService(
            AutoBidRepository autoBidRepository,
            AutoBiddingEngineService autoBiddingEngineService,
            CurrentBidCacheService currentBidCacheService) {

        this.autoBidRepository = autoBidRepository;
        this.autoBiddingEngineService = autoBiddingEngineService;
        this.currentBidCacheService = currentBidCacheService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void recoverOnStartup() {
        logger.info("Starting automatic bidding recovery.");
        recoverPendingAutomaticBids();
    }

    @Scheduled(
            fixedDelayString =
                    "${bidding.auto-bid-recovery.fixed-delay-ms:60000}"
    )
    public void recoverPeriodically() {
        recoverPendingAutomaticBids();
    }

    public void recoverPendingAutomaticBids() {

        List<UUID> auctionIds;

        try {
            auctionIds = autoBidRepository
                    .findDistinctAuctionIdsByStatus(AutoBidStatus.ACTIVE);

        } catch (RuntimeException exception) {

            logger.error(
                    "Unable to retrieve auctions for automatic bidding recovery.",
                    exception
            );

            return;
        }

        for (UUID auctionId : auctionIds) {

            try {

                autoBiddingEngineService.processAutomaticBids(auctionId);

                currentBidCacheService.refreshCache(auctionId);

                logger.debug(
                        "Automatic bidding recovery completed for auction ID: {}",
                        auctionId
                );

            } catch (RuntimeException exception) {

                logger.error(
                        "Automatic bidding recovery failed for auction ID: {}",
                        auctionId,
                        exception
                );
            }
        }
    }
}
