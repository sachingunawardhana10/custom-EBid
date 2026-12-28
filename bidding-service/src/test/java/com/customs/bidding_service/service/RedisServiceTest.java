
package com.customs.bidding_service.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class RedisServiceTest {

    @Autowired
    private RedisService redisService;

    @Test
    void shouldSaveRetrieveAndDeleteData() {

        String key = "test:" + UUID.randomUUID();
        String value = "Hello Redis";

        // Save data
        redisService.save(key, value);

        // Retrieve data
        assertEquals(value, redisService.get(key));

        // Check key exists
        assertTrue(redisService.exists(key));

        // Delete data
        redisService.delete(key);

        // Verify deletion
        assertFalse(redisService.exists(key));
    }

    @Test
    void shouldReturnTrueWhenRedisIsAvailable() {

        assertTrue(
                redisService.isAvailable(),
                "Redis should be available during this integration test."
        );
    }
}
