package com.ewallet.partition;

import com.ewallet.domain.Account;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Represents a logical partition (shard) containing accounts.
 * Each partition has multiple replica nodes with one leader.
 */
public class Partition {

    private static final Logger logger = LoggerFactory.getLogger(Partition.class);

    private final int partitionId;
    private final ConcurrentMap<String, Account> accounts;
    private final List<PartitionNode> nodes;
    private volatile PartitionNode leader;
    private final ReentrantReadWriteLock rwLock;

    public Partition(int partitionId, int replicaCount) {
        this.partitionId = partitionId;
        this.accounts = new ConcurrentHashMap<>();
        this.nodes = new ArrayList<>();
        this.rwLock = new ReentrantReadWriteLock();

        // Create replica nodes
        for (int i = 0; i < replicaCount; i++) {
            PartitionNode node = new PartitionNode(partitionId);
            nodes.add(node);
        }

        // Elect first node as initial leader
        if (!nodes.isEmpty()) {
            nodes.get(0).setState(NodeState.LEADER);
            this.leader = nodes.get(0);
            logger.info("Partition {} initialized with leader node {}", partitionId, leader.getNodeId());
        }
    }

    public int getPartitionId() {
        return partitionId;
    }

    public PartitionNode getLeader() {
        return leader;
    }

    public void setLeader(PartitionNode leader) {
        this.leader = leader;
    }

    public List<PartitionNode> getNodes() {
        return new ArrayList<>(nodes);
    }

    public List<PartitionNode> getFollowers() {
        List<PartitionNode> followers = new ArrayList<>();
        for (PartitionNode node : nodes) {
            if (node.isFollower()) {
                followers.add(node);
            }
        }
        return followers;
    }

    /**
     * Creates a new account in this partition.
     * Only the leader should call this method.
     */
    public Account createAccount(String accountNumber, BigDecimal initialBalance) {
        rwLock.writeLock().lock();
        try {
            if (accounts.containsKey(accountNumber)) {
                throw new IllegalArgumentException("Account already exists: " + accountNumber);
            }
            Account account = new Account(accountNumber, partitionId, initialBalance);
            accounts.put(accountNumber, account);
            logger.info("Account created: {} in partition {}", accountNumber, partitionId);
            return account;
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    /**
     * Retrieves an account by account number.
     */
    public Optional<Account> getAccount(String accountNumber) {
        rwLock.readLock().lock();
        try {
            return Optional.ofNullable(accounts.get(accountNumber));
        } finally {
            rwLock.readLock().unlock();
        }
    }

    /**
     * Checks if an account exists in this partition.
     */
    public boolean hasAccount(String accountNumber) {
        return accounts.containsKey(accountNumber);
    }

    /**
     * Returns all accounts in this partition.
     */
    public Collection<Account> getAllAccounts() {
        return new ArrayList<>(accounts.values());
    }

    /**
     * Gets the current state snapshot for replication.
     */
    public ConcurrentMap<String, Account> getStateSnapshot() {
        return new ConcurrentHashMap<>(accounts);
    }

    /**
     * Applies replicated state from leader.
     */
    public void applyReplicatedState(ConcurrentMap<String, Account> state) {
        rwLock.writeLock().lock();
        try {
            accounts.clear();
            accounts.putAll(state);
            logger.debug("Replicated state applied to partition {}", partitionId);
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    @Override
    public String toString() {
        return "Partition{" +
                "partitionId=" + partitionId +
                ", accountCount=" + accounts.size() +
                ", nodeCount=" + nodes.size() +
                ", leader=" + (leader != null ? leader.getNodeId() : "none") +
                '}';
    }
}
