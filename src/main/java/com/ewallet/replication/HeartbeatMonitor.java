package com.ewallet.replication;

import com.ewallet.config.HeartbeatConfig;
import com.ewallet.partition.NodeState;
import com.ewallet.partition.Partition;
import com.ewallet.partition.PartitionManager;
import com.ewallet.partition.PartitionNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Handles heartbeat monitoring and detection of leader failures.
 * Runs periodically to check the health of all nodes.
 */
@Component
public class HeartbeatMonitor {

    private static final Logger logger = LoggerFactory.getLogger(HeartbeatMonitor.class);

    private final PartitionManager partitionManager;
    private final LeaderElection leaderElection;
    private final HeartbeatConfig config;

    public HeartbeatMonitor(PartitionManager partitionManager, 
                           LeaderElection leaderElection,
                           HeartbeatConfig config) {
        this.partitionManager = partitionManager;
        this.leaderElection = leaderElection;
        this.config = config;
    }

    /**
     * Periodically sends heartbeats from leader to followers
     * and checks for leader failures.
     */
    @Scheduled(fixedRateString = "${ewallet.heartbeat.interval-ms:1000}")
    public void performHeartbeatCheck() {
        for (Partition partition : partitionManager.getAllPartitions()) {
            PartitionNode leader = partition.getLeader();
            
            if (leader != null && leader.isLeader()) {
                // Leader sends heartbeat to followers
                sendHeartbeatToFollowers(partition);
            }
            
            // Check if leader is still responsive
            checkLeaderHealth(partition);
        }
    }

    /**
     * Simulates leader sending heartbeat to followers.
     */
    private void sendHeartbeatToFollowers(Partition partition) {
        PartitionNode leader = partition.getLeader();
        if (leader == null) return;

        for (PartitionNode follower : partition.getFollowers()) {
            // Update follower's heartbeat timestamp (simulating heartbeat receipt)
            follower.updateHeartbeat();
            logger.trace("Heartbeat sent from leader {} to follower {} in partition {}",
                    leader.getNodeId(), follower.getNodeId(), partition.getPartitionId());
        }
        
        // Update leader's own heartbeat
        leader.updateHeartbeat();
    }

    /**
     * Checks if the leader is healthy. If not, triggers election.
     */
    private void checkLeaderHealth(Partition partition) {
        PartitionNode leader = partition.getLeader();
        
        if (leader == null) {
            logger.warn("Partition {} has no leader, triggering election", partition.getPartitionId());
            leaderElection.electLeader(partition);
            return;
        }

        Duration timeSinceLastHeartbeat = Duration.between(leader.getLastHeartbeat(), Instant.now());
        
        if (timeSinceLastHeartbeat.toMillis() > config.getTimeoutMs()) {
            logger.warn("Leader {} for partition {} is unresponsive ({}ms since last heartbeat)",
                    leader.getNodeId(), partition.getPartitionId(), timeSinceLastHeartbeat.toMillis());
            
            // Mark leader as offline and trigger election
            leader.setState(NodeState.OFFLINE);
            leaderElection.electLeader(partition);
        }
    }

    /**
     * Simulates a leader failure for testing purposes.
     */
    public void simulateLeaderFailure(int partitionId) {
        Partition partition = partitionManager.getPartition(partitionId);
        PartitionNode leader = partition.getLeader();
        
        if (leader != null) {
            logger.info("Simulating failure of leader {} in partition {}", 
                    leader.getNodeId(), partitionId);
            leader.setState(NodeState.OFFLINE);
        }
    }
}
