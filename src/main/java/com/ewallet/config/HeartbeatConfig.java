package com.ewallet.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration properties for heartbeat and leader election.
 */
@Configuration
@ConfigurationProperties(prefix = "ewallet.heartbeat")
public class HeartbeatConfig {

    private long intervalMs = 1000;
    private long timeoutMs = 3000;

    public long getIntervalMs() {
        return intervalMs;
    }

    public void setIntervalMs(long intervalMs) {
        this.intervalMs = intervalMs;
    }

    public long getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(long timeoutMs) {
        this.timeoutMs = timeoutMs;
    }
}
