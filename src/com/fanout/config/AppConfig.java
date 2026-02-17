package com.fanout.config;

/**
 * Application configuration POJO.
 * Loaded from config.json for externalized settings.
 */
public class AppConfig {
    public int queueCapacity;
    public int threadPoolSize;
    public RetryPolicy retryPolicy;
    public SinksConfig sinks;

    public static class RetryPolicy {
        public int maxRetries;
        public long initialBackoffMs;
    }

    public static class SinksConfig {
        public SinkConfig rest;
        public SinkConfig database;
        public SinkConfig s3;
        public SinkConfig kafka;
    }

    public static class SinkConfig {
        public boolean enabled;
        public int rateLimitPerSec;
    }
}
