package com.ewallet.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration properties for transaction processing.
 */
@Configuration
@ConfigurationProperties(prefix = "ewallet.transaction")
public class TransactionConfig {

    private long timeoutMs = 5000;

    public long getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(long timeoutMs) {
        this.timeoutMs = timeoutMs;
    }
}
