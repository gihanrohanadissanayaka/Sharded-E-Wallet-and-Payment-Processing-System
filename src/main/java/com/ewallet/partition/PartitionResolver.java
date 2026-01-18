package com.ewallet.partition;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Resolves which partition an account belongs to using hash-based partitioning.
 */
@Component
public class PartitionResolver {

    private final int partitionCount;

    public PartitionResolver(@Value("${ewallet.partitions.count:3}") int partitionCount) {
        this.partitionCount = partitionCount;
    }

    /**
     * Resolves the partition ID for a given account number.
     * Uses consistent hashing to ensure the same account always maps to the same partition.
     * 
     * @param accountNumber The account number
     * @return The partition ID (0 to partitionCount-1)
     */
    public int resolvePartition(String accountNumber) {
        if (accountNumber == null || accountNumber.isEmpty()) {
            throw new IllegalArgumentException("Account number cannot be null or empty");
        }
        return Math.abs(accountNumber.hashCode()) % partitionCount;
    }

    /**
     * Checks if two accounts belong to the same partition.
     */
    public boolean isSamePartition(String accountNumber1, String accountNumber2) {
        return resolvePartition(accountNumber1) == resolvePartition(accountNumber2);
    }

    public int getPartitionCount() {
        return partitionCount;
    }
}
