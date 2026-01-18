package com.ewallet.domain;

/**
 * Type of transaction based on partition involvement.
 */
public enum TransactionType {
    WITHIN_PARTITION,  // Both accounts in same partition
    CROSS_PARTITION    // Accounts in different partitions
}
