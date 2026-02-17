package com.fanout.sink;

import com.fanout.model.Record;
import com.fanout.ratelimit.RateLimiter;
import com.fanout.ratelimit.TokenBucketRateLimiter;
import com.fanout.transformer.JsonTransformer;
import com.fanout.transformer.Transformer;

/**
 * Mock S3 sink with configurable rate limiting.
 */
public class S3Sink implements Sink {
    private final RateLimiter rateLimiter;
    private final Transformer transformer;
    private final int rateLimit;

    public S3Sink(int rateLimitPerSec) {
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

            // Simulate S3 upload (mock - no actual AWS SDK)
            simulateS3Upload(payload);

            return true;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    private void simulateS3Upload(byte[] payload) throws InterruptedException {
        // Simulate S3 upload latency (5-15ms)
        Thread.sleep((long) (Math.random() * 10) + 5);
        
        // Simulate occasional failures (4% failure rate)
        if (Math.random() < 0.04) {
            throw new RuntimeException("Simulated S3 timeout");
        }
    }

    @Override
    public String getName() {
        return "S3Sink";
    }

    @Override
    public void shutdown() {
        rateLimiter.shutdown();
    }
}
