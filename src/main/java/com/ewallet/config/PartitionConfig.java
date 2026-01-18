package com.ewallet.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration properties for partition management.
 */
@Configuration
@ConfigurationProperties(prefix = "ewallet.partitions")
public class PartitionConfig {

    private int count = 3;
    private int replicasPerPartition = 3;

    public int getCount() {
        return count;
    }

    public void setCount(int count) {
        this.count = count;
    }

    public int getReplicasPerPartition() {
        return replicasPerPartition;
    }

    public void setReplicasPerPartition(int replicasPerPartition) {
        this.replicasPerPartition = replicasPerPartition;
    }
}
