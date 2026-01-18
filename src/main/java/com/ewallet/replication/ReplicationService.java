package com.ewallet.replication;

import com.ewallet.domain.Account;
import com.ewallet.partition.Partition;
import com.ewallet.partition.PartitionManager;
import com.ewallet.partition.PartitionNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentMap;

/**
 * Handles state replication from leader to follower nodes.
 * Ensures all replicas have consistent data.
 */
@Component
public class ReplicationService {

    private static final Logger logger = LoggerFactory.getLogger(ReplicationService.class);

    private final PartitionManager partitionManager;

    public ReplicationService(PartitionManager partitionManager) {
        this.partitionManager = partitionManager;
    }

    /**
     * Replicates the current state from leader to all followers.
     * This is called after every write operation on the leader.
     */
    public void replicateToFollowers(Partition partition) {
        PartitionNode leader = partition.getLeader();
        
        if (leader == null || !leader.isLeader()) {
            logger.warn("Cannot replicate: no leader for partition {}", partition.getPartitionId());
            return;
        }

        // Get current state snapshot from leader
        ConcurrentMap<String, Account> stateSnapshot = partition.getStateSnapshot();

        // Replicate to each follower
        for (PartitionNode follower : partition.getFollowers()) {
            try {
                replicateToNode(partition, follower, stateSnapshot);
            } catch (Exception e) {
                logger.error("Failed to replicate to follower {} in partition {}: {}",
                        follower.getNodeId(), partition.getPartitionId(), e.getMessage());
            }
        }

        logger.debug("Replicated state to {} followers in partition {}",
                partition.getFollowers().size(), partition.getPartitionId());
    }

    /**
     * Replicates state to a specific follower node.
     */
    private void replicateToNode(Partition partition, PartitionNode follower, 
                                  ConcurrentMap<String, Account> state) {
        // In a real distributed system, this would be a network call
        // For simulation, we directly update the follower's view
        
        logger.trace("Replicating {} accounts to follower {} in partition {}",
                state.size(), follower.getNodeId(), partition.getPartitionId());
        
        // Simulate network latency
        try {
            Thread.sleep(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // In a real system, follower would apply the state
        // Here we're simulating by keeping state in the partition
        follower.updateHeartbeat();
    }

    /**
     * Periodic replication to ensure eventual consistency.
     */
    @Scheduled(fixedRate = 5000)
    public void periodicReplication() {
        for (Partition partition : partitionManager.getAllPartitions()) {
            if (partition.getLeader() != null && partition.getLeader().isLeader()) {
                replicateToFollowers(partition);
            }
        }
    }

    /**
     * Synchronizes a new or recovering follower with the current state.
     */
    public void synchronizeFollower(Partition partition, PartitionNode follower) {
        logger.info("Synchronizing follower {} with partition {} state",
                follower.getNodeId(), partition.getPartitionId());
        
        ConcurrentMap<String, Account> stateSnapshot = partition.getStateSnapshot();
        replicateToNode(partition, follower, stateSnapshot);
        
        logger.info("Follower {} synchronized with {} accounts",
                follower.getNodeId(), stateSnapshot.size());
    }
}
