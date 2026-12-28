
package com.customs.bidding_service.service;

import com.customs.bidding_service.entity.Bid;
import com.customs.bidding_service.entity.BidStatus;
import com.customs.bidding_service.repository.BidRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class CurrentBidCacheService {

    private static final Logger logger =
            LoggerFactory.getLogger(CurrentBidCacheService.class);

    private static final String KEY_PREFIX =
            "auction:highest-bid:";

    private final BidRepository bidRepository;
    private final RedisService redisService;

    public CurrentBidCacheService(
            BidRepository bidRepository,
            RedisService redisService) {

        this.bidRepository = bidRepository;
        this.redisService = redisService;
    }

    // Refresh the highest bid cache using PostgreSQL data.
    public void refreshCache(UUID auctionId) {

        if (auctionId == null) {
            throw new IllegalArgumentException(
                    "Auction ID is required."
            );
        }

        Optional<Bid> highestBid =
                bidRepository
                        .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                                auctionId,
                                BidStatus.VALID
                        );

        String cacheKey = KEY_PREFIX + auctionId;

        try {

            if (highestBid.isPresent()) {

                String highestAmount =
                        highestBid.get().getAmount().toPlainString();

                redisService.save(cacheKey, highestAmount);

            } else {

                redisService.delete(cacheKey);
            }

        } catch (RuntimeException exception) {

            logger.warn(
                    "Unable to refresh Redis cache for auction {}: {}",
                    auctionId,
                    exception.getMessage()
            );
        }
    }

    // Rebuild all highest-bid cache entries from PostgreSQL.
    public void recoverAllCaches() {

        List<UUID> auctionIds;

        try {

            auctionIds =
                    bidRepository.findDistinctAuctionIdsByStatus(
                            BidStatus.VALID
                    );

        } catch (RuntimeException exception) {

            logger.error(
                    "Unable to retrieve auction IDs for Redis recovery.",
                    exception
            );

            return;
        }

        logger.info(
                "Starting Redis cache recovery for {} auctions.",
                auctionIds.size()
        );

        for (UUID auctionId : auctionIds) {

            refreshCache(auctionId);
        }

        logger.info(
                "Redis cache recovery completed."
        );
    }
}
