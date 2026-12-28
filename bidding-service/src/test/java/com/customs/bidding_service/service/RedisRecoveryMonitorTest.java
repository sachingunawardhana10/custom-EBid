package com.customs.bidding_service.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

class RedisRecoveryMonitorTest {

    private RedisService redisService;
    private CurrentBidCacheService currentBidCacheService;
    private RedisRecoveryMonitor redisRecoveryMonitor;

    @BeforeEach
    void setUp() {
        redisService = mock(RedisService.class);
        currentBidCacheService = mock(CurrentBidCacheService.class);

        redisRecoveryMonitor = new RedisRecoveryMonitor(
                redisService,
                currentBidCacheService
        );
    }

    @Test
    void shouldRecoverCacheWhenRedisIsAvailableAtStartup() {

        when(redisService.isAvailable()).thenReturn(true);

        redisRecoveryMonitor.checkRedisOnStartup();

        verify(currentBidCacheService, times(1)).recoverAllCaches();
    }

    @Test
    void shouldNotRecoverCacheWhenRedisIsUnavailableAtStartup() {

        when(redisService.isAvailable()).thenReturn(false);

        redisRecoveryMonitor.checkRedisOnStartup();

        verify(currentBidCacheService, never()).recoverAllCaches();
    }

    @Test
    void shouldRecoverCacheWhenRedisConnectionIsRestored() {

        when(redisService.isAvailable())
                .thenReturn(false)
                .thenReturn(true);

        redisRecoveryMonitor.checkRedisOnStartup();
        redisRecoveryMonitor.monitorRedis();

        verify(currentBidCacheService, times(1)).recoverAllCaches();
    }

    @Test
    void shouldNotRecoverCacheAgainWhileRedisRemainsAvailable() {

        when(redisService.isAvailable()).thenReturn(true);

        redisRecoveryMonitor.checkRedisOnStartup();
        redisRecoveryMonitor.monitorRedis();
        redisRecoveryMonitor.monitorRedis();

        verify(currentBidCacheService, times(1)).recoverAllCaches();
    }
}