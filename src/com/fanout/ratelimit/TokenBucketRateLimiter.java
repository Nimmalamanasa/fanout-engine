package com.fanout.ratelimit;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * Token bucket rate limiter using Semaphore.
 * Permits are refilled periodically by a ScheduledExecutorService.
 */
public class TokenBucketRateLimiter implements RateLimiter {
    private final Semaphore semaphore;
    private final int maxPermits;
    private final int refillRate; // permits per second
    private final ScheduledExecutorService scheduler;

    public TokenBucketRateLimiter(int maxPermits, int refillRate) {
        this.maxPermits = maxPermits;
        this.refillRate = refillRate;
        this.semaphore = new Semaphore(maxPermits);
        this.scheduler = Executors.newScheduledThreadPool(1);

        // Refill permits every second
        scheduler.scheduleAtFixedRate(this::refill, 1, 1, TimeUnit.SECONDS);
    }

    private void refill() {
        int available = semaphore.availablePermits();
        int toAdd = Math.min(refillRate, maxPermits - available);
        if (toAdd > 0) {
            semaphore.release(toAdd);
        }
    }

    @Override
    public void acquire() throws InterruptedException {
        semaphore.acquire();
    }

    @Override
    public boolean tryAcquire() {
        return semaphore.tryAcquire();
    }

    @Override
    public void shutdown() {
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
