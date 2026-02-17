package com.fanout.sink;

import com.fanout.model.Record;
import com.fanout.ratelimit.RateLimiter;
import com.fanout.ratelimit.TokenBucketRateLimiter;
import com.fanout.transformer.JsonTransformer;
import com.fanout.transformer.Transformer;

/**
 * Mock REST API sink with configurable rate limiting.
 */
public class RestSink implements Sink {
    private final RateLimiter rateLimiter;
    private final Transformer transformer;
    private final int rateLimit;

    public RestSink(int rateLimitPerSec) {
        this.rateLimit = rateLimitPerSec;
        this.rateLimiter = new TokenBucketRateLimiter(rateLimit, rateLimit);
        this.transformer = new JsonTransformer();
    }

    @Override
    public boolean send(Record record) {
        try {
            // Rate limiting - blocks if no permits available
            rateLimiter.acquire();

            // Transform record to JSON
            byte[] payload = transformer.transform(record);

            // Simulate REST API call (mock - no actual HTTP)
            simulateNetworkCall(payload);

            return true;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (Exception e) {
            // Return false to trigger retry - Dispatcher logs the error
            return false;
        }
    }

    private void simulateNetworkCall(byte[] payload) throws InterruptedException {
        // Simulate network latency (1-5ms)
        Thread.sleep((long) (Math.random() * 4) + 1);
        
        // Simulate occasional failures (5% failure rate)
        if (Math.random() < 0.05) {
            throw new RuntimeException("Simulated REST API error");
        }
    }

    @Override
    public String getName() {
        return "RestSink";
    }

    @Override
    public void shutdown() {
        rateLimiter.shutdown();
    }
}
