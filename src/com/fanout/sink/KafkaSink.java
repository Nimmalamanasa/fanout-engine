package com.fanout.sink;

import com.fanout.model.Record;
import com.fanout.ratelimit.RateLimiter;
import com.fanout.ratelimit.TokenBucketRateLimiter;
import com.fanout.transformer.JsonTransformer;
import com.fanout.transformer.Transformer;

/**
 * Mock Kafka sink with configurable rate limiting.
 */
public class KafkaSink implements Sink {
    private final RateLimiter rateLimiter;
    private final Transformer transformer;
    private final int rateLimit;

    public KafkaSink(int rateLimitPerSec) {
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

            // Simulate Kafka produce (mock - no actual Kafka client)
            simulateKafkaProduce(payload);

            return true;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    private void simulateKafkaProduce(byte[] payload) throws InterruptedException {
        // Simulate Kafka produce latency (2-8ms)
        Thread.sleep((long) (Math.random() * 6) + 2);
        
        // Simulate occasional failures (3.5% failure rate)
        if (Math.random() < 0.035) {
            throw new RuntimeException("Simulated Kafka broker unavailable");
        }
    }

    @Override
    public String getName() {
        return "KafkaSink";
    }

    @Override
    public void shutdown() {
        rateLimiter.shutdown();
    }
}
