package com.ewallet.partition;

import com.ewallet.config.PartitionConfig;
import com.ewallet.domain.Account;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Manages all partitions in the system.
 * Acts as the entry point for partition-related operations.
 */
@Component
public class PartitionManager {

    private static final Logger logger = LoggerFactory.getLogger(PartitionManager.class);

    private final PartitionConfig config;
    private final PartitionResolver resolver;
    private final ConcurrentMap<Integer, Partition> partitions;

    public PartitionManager(PartitionConfig config) {
        this.config = config;
        this.resolver = new PartitionResolver(config.getCount());
        this.partitions = new ConcurrentHashMap<>();
    }

    @PostConstruct
    public void initialize() {
        logger.info("Initializing {} partitions with {} replicas each", 
                config.getCount(), config.getReplicasPerPartition());
        
        for (int i = 0; i < config.getCount(); i++) {
            Partition partition = new Partition(i, config.getReplicasPerPartition());
            partitions.put(i, partition);
            logger.info("Created partition {}", i);
        }
    }

    /**
     * Resolves the partition ID for an account number.
     */
    public int resolvePartitionId(String accountNumber) {
        return resolver.resolvePartition(accountNumber);
    }

    /**
     * Gets a partition by ID.
     */
    public Partition getPartition(int partitionId) {
        Partition partition = partitions.get(partitionId);
        if (partition == null) {
            throw new IllegalArgumentException("Partition not found: " + partitionId);
        }
        return partition;
    }

    /**
     * Gets the partition for a specific account number.
     */
    public Partition getPartitionForAccount(String accountNumber) {
        int partitionId = resolvePartitionId(accountNumber);
        return getPartition(partitionId);
    }

    /**
     * Gets the leader node for a specific account.
     */
    public PartitionNode getLeaderForAccount(String accountNumber) {
        Partition partition = getPartitionForAccount(accountNumber);
        return partition.getLeader();
    }

    /**
     * Checks if two accounts are in the same partition.
     */
    public boolean isSamePartition(String accountNumber1, String accountNumber2) {
        return resolver.isSamePartition(accountNumber1, accountNumber2);
    }

    /**
     * Gets all partitions.
     */
    public List<Partition> getAllPartitions() {
        return new ArrayList<>(partitions.values());
    }

    /**
     * Finds an account across all partitions.
     */
    public Optional<Account> findAccount(String accountNumber) {
        Partition partition = getPartitionForAccount(accountNumber);
        return partition.getAccount(accountNumber);
    }

    /**
     * Checks if an account exists in the system.
     */
    public boolean accountExists(String accountNumber) {
        return findAccount(accountNumber).isPresent();
    }

    public PartitionResolver getResolver() {
        return resolver;
    }

    public int getPartitionCount() {
        return config.getCount();
    }
}
