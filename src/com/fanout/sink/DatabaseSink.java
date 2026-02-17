package com.fanout.sink;

import com.fanout.model.Record;
import com.fanout.ratelimit.RateLimiter;
import com.fanout.ratelimit.TokenBucketRateLimiter;
import com.fanout.transformer.JsonTransformer;
import com.fanout.transformer.Transformer;

/**
 * Mock Database sink with configurable rate limiting.
 */
public class DatabaseSink implements Sink {
    private final RateLimiter rateLimiter;
    private final Transformer transformer;
    private final int rateLimit;

    public DatabaseSink(int rateLimitPerSec) {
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

            // Simulate database write (mock - no actual DB)
            simulateDatabaseWrite(payload);

            return true;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    private void simulateDatabaseWrite(byte[] payload) throws InterruptedException {
        // Simulate DB write latency (0.5-2ms)
        Thread.sleep((long) ((Math.random() * 1.5) + 0.5));
        
        // Simulate occasional failures (3% failure rate)
        if (Math.random() < 0.03) {
            throw new RuntimeException("Simulated database connection error");
        }
    }

    @Override
    public String getName() {
        return "DatabaseSink";
    }

    @Override
    public void shutdown() {
        rateLimiter.shutdown();
    }
}
