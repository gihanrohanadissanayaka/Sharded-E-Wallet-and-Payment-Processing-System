package com.ewallet.partition;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Represents a single node (replica) in a partition.
 * Each partition has multiple nodes for high availability.
 */
public class PartitionNode {

    private final String nodeId;
    private final int partitionId;
    private final AtomicReference<NodeState> state;
    private volatile Instant lastHeartbeat;
    private volatile long term; // Election term for leader election

    public PartitionNode(int partitionId) {
        this.nodeId = UUID.randomUUID().toString();
        this.partitionId = partitionId;
        this.state = new AtomicReference<>(NodeState.FOLLOWER);
        this.lastHeartbeat = Instant.now();
        this.term = 0;
    }

    public PartitionNode(String nodeId, int partitionId) {
        this.nodeId = nodeId;
        this.partitionId = partitionId;
        this.state = new AtomicReference<>(NodeState.FOLLOWER);
        this.lastHeartbeat = Instant.now();
        this.term = 0;
    }

    public String getNodeId() {
        return nodeId;
    }

    public int getPartitionId() {
        return partitionId;
    }

    public NodeState getState() {
        return state.get();
    }

    public void setState(NodeState newState) {
        this.state.set(newState);
    }

    public boolean isLeader() {
        return state.get() == NodeState.LEADER;
    }

    public boolean isFollower() {
        return state.get() == NodeState.FOLLOWER;
    }

    public Instant getLastHeartbeat() {
        return lastHeartbeat;
    }

    public void updateHeartbeat() {
        this.lastHeartbeat = Instant.now();
    }

    public long getTerm() {
        return term;
    }

    public void incrementTerm() {
        this.term++;
    }

    public void setTerm(long term) {
        this.term = term;
    }

    /**
     * Attempts to become leader (atomic operation).
     */
    public boolean tryBecomeLeader() {
        return state.compareAndSet(NodeState.CANDIDATE, NodeState.LEADER);
    }

    /**
     * Attempts to become candidate for election.
     */
    public boolean tryBecomeCandidate() {
        return state.compareAndSet(NodeState.FOLLOWER, NodeState.CANDIDATE);
    }

    /**
     * Steps down from leader to follower.
     */
    public void stepDown() {
        state.set(NodeState.FOLLOWER);
    }

    @Override
    public String toString() {
        return "PartitionNode{" +
                "nodeId='" + nodeId + '\'' +
                ", partitionId=" + partitionId +
                ", state=" + state.get() +
                ", term=" + term +
                '}';
    }
}
