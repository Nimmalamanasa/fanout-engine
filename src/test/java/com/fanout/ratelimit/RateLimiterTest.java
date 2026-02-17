package com.fanout.ratelimit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test that verifies rate limiter blocks when permits are exhausted.
 */
class RateLimiterTest {

    @Test
    void testRateLimiterBlocks() throws InterruptedException {
        // Create rate limiter with 2 permits per second (fast refill for testing)
        TokenBucketRateLimiter rateLimiter = new TokenBucketRateLimiter(2, 2);

        // First 2 acquires should be immediate
        long start1 = System.currentTimeMillis();
        rateLimiter.acquire();
        rateLimiter.acquire();
        long elapsed1 = System.currentTimeMillis() - start1;

        assertTrue(elapsed1 < 100, "First 2 acquires should be immediate (< 100ms)");

        // Third acquire should block until refill (approximately 500ms for 1 permit)
        long start2 = System.currentTimeMillis();
        rateLimiter.acquire();
        long elapsed2 = System.currentTimeMillis() - start2;

        assertTrue(elapsed2 >= 400, "Third acquire should block for at least 400ms");
        assertTrue(elapsed2 < 1200, "Third acquire should not block more than 1200ms");
    }

    @Test
    void testRateLimiterMultiplePermits() throws InterruptedException {
        // Create rate limiter with 10 permits
        TokenBucketRateLimiter rateLimiter = new TokenBucketRateLimiter(10, 10);

        // Should be able to acquire 10 times immediately
        long start = System.currentTimeMillis();
        for (int i = 0; i < 10; i++) {
            rateLimiter.acquire();
        }
        long elapsed = System.currentTimeMillis() - start;

        assertTrue(elapsed < 200, "10 acquires with 10 permits should be fast");
    }

    @Test
    void testRateLimiterRefills() throws InterruptedException {
        // Create rate limiter with 1 permit per second
        TokenBucketRateLimiter rateLimiter = new TokenBucketRateLimiter(1, 1);

        // Exhaust permit
        rateLimiter.acquire();

        // Wait for refill (1 second)
        Thread.sleep(1100);

        // Should have new permit available
        long start = System.currentTimeMillis();
        rateLimiter.acquire();
        long elapsed = System.currentTimeMillis() - start;

        assertTrue(elapsed < 100, "After refill, acquire should be immediate");
    }
}
