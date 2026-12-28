
package com.customs.bidding_service.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class RedisRecoveryMonitor {

    private static final Logger logger =
            LoggerFactory.getLogger(RedisRecoveryMonitor.class);

    private final RedisService redisService;
    private final CurrentBidCacheService currentBidCacheService;

    private boolean redisWasAvailable = false;

    public RedisRecoveryMonitor(
            RedisService redisService,
            CurrentBidCacheService currentBidCacheService) {

        this.redisService = redisService;
        this.currentBidCacheService = currentBidCacheService;
    }

    // Check Redis and recover cache when the application starts.
    @EventListener(ApplicationReadyEvent.class)
    public synchronized void checkRedisOnStartup() {

        boolean available = redisService.isAvailable();

        logger.info(
                "Redis startup availability check: {}",
                available
        );

        redisWasAvailable = available;

        if (available) {

            logger.info(
                    "Redis is available at startup. Starting cache recovery."
            );

            currentBidCacheService.recoverAllCaches();

        } else {

            logger.warn(
                    "Redis is unavailable at startup. Waiting for reconnection."
            );
        }
    }

    // Check Redis availability periodically.
    @Scheduled(
            fixedDelayString =
                    "${bidding.redis-recovery.check-interval-ms:10000}"
    )
    public synchronized void monitorRedis() {

        boolean available = redisService.isAvailable();

        logger.info(
                "Redis periodic availability check: {}",
                available
        );

        if (available && !redisWasAvailable) {

            logger.info(
                    "Redis connection restored. Starting cache recovery."
            );

            currentBidCacheService.recoverAllCaches();

        } else if (!available && redisWasAvailable) {

            logger.warn(
                    "Redis connection lost. Waiting for reconnection."
            );
        }

        redisWasAvailable = available;
    }
}
