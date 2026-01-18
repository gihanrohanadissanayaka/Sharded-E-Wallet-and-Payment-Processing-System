package com.ewallet.domain;

/**
 * Represents the status of a transaction.
 */
public enum TransactionStatus {
    PENDING,      // Transaction is queued
    PREPARING,    // In 2PC prepare phase (for cross-partition)
    PREPARED,     // Prepare phase successful
    COMMITTING,   // Commit in progress
    COMPLETED,    // Successfully completed
    ABORTING,     // Abort in progress
    FAILED,       // Transaction failed
    ROLLED_BACK   // Transaction was rolled back
}
