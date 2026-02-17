package com.fanout.ratelimit;

/**
 * Interface for rate limiting implementations.
 */
public interface RateLimiter {
    /**
     * Acquires a permit to proceed. Blocks if no permits are available.
     * @throws InterruptedException if interrupted while waiting
     */
    void acquire() throws InterruptedException;

    /**
     * Attempts to acquire a permit without blocking.
     * @return true if permit was acquired, false otherwise
     */
    boolean tryAcquire();

    /**
     * Cleanup resources.
     */
    void shutdown();
}
