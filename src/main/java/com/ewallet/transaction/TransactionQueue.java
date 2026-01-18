package com.ewallet.transaction;

import com.ewallet.domain.Transaction;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Thread-safe queue for transaction processing.
 * Ensures FIFO (First-In-First-Out) ordering of transactions.
 */
public class TransactionQueue {

    private final BlockingQueue<Transaction> queue;
    private final int partitionId;

    public TransactionQueue(int partitionId) {
        this.queue = new LinkedBlockingQueue<>();
        this.partitionId = partitionId;
    }

    /**
     * Adds a transaction to the queue.
     */
    public void enqueue(Transaction transaction) {
        queue.offer(transaction);
    }

    /**
     * Takes the next transaction from the queue (blocks if empty).
     */
    public Transaction dequeue() throws InterruptedException {
        return queue.take();
    }

    /**
     * Polls for the next transaction with a timeout.
     */
    public Transaction poll(long timeout, TimeUnit unit) throws InterruptedException {
        return queue.poll(timeout, unit);
    }

    /**
     * Peeks at the next transaction without removing it.
     */
    public Transaction peek() {
        return queue.peek();
    }

    /**
     * Returns the current queue size.
     */
    public int size() {
        return queue.size();
    }

    /**
     * Checks if the queue is empty.
     */
    public boolean isEmpty() {
        return queue.isEmpty();
    }

    public int getPartitionId() {
        return partitionId;
    }
}
