
package com.customs.bidding_service.service;

import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class RedisService {

    private final StringRedisTemplate redisTemplate;

    public RedisService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    // Save data in Redis
    public void save(String key, String value) {
        redisTemplate.opsForValue().set(key, value);
    }

    // Save data with expiration time
    public void save(String key, String value, long expirationSeconds) {
        redisTemplate.opsForValue().set(
                key,
                value,
                Duration.ofSeconds(expirationSeconds)
        );
    }

    // Retrieve data from Redis
    public String get(String key) {
        return redisTemplate.opsForValue().get(key);
    }

    // Delete data from Redis
    public void delete(String key) {
        redisTemplate.delete(key);
    }

    // Check whether a key exists
    public boolean exists(String key) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    // Check whether Redis is reachable
    public boolean isAvailable() {

        RedisConnection connection = null;

        try {
            connection = redisTemplate
                    .getConnectionFactory()
                    .getConnection();

            String response = connection.ping();

            return "PONG".equalsIgnoreCase(response);

        } catch (RuntimeException exception) {
            return false;

        } finally {
            if (connection != null) {
                connection.close();
            }
        }
    }
}
