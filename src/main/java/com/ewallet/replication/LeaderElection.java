package com.ewallet.replication;

import com.ewallet.partition.NodeState;
import com.ewallet.partition.Partition;
import com.ewallet.partition.PartitionNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Implements leader election for partition nodes.
 * Uses a simplified election mechanism based on node ordering and voting.
 */
@Component
public class LeaderElection {

    private static final Logger logger = LoggerFactory.getLogger(LeaderElection.class);

    private final ReentrantLock electionLock = new ReentrantLock();

    /**
     * Elects a new leader for the given partition.
     * Uses a simple algorithm: first healthy follower becomes the new leader.
     */
    public PartitionNode electLeader(Partition partition) {
        electionLock.lock();
        try {
            logger.info("Starting leader election for partition {}", partition.getPartitionId());

            // Get current term from old leader
            PartitionNode oldLeader = partition.getLeader();
            long newTerm = (oldLeader != null) ? oldLeader.getTerm() + 1 : 1;

            // Find the first healthy node to become leader
            List<PartitionNode> nodes = partition.getNodes();
            PartitionNode newLeader = null;

            for (PartitionNode node : nodes) {
                if (node.getState() != NodeState.OFFLINE) {
                    // Node is a candidate
                    node.setState(NodeState.CANDIDATE);
                    node.incrementTerm();
                    
                    // Simple election: first available node wins
                    if (newLeader == null) {
                        if (node.tryBecomeLeader()) {
                            newLeader = node;
                            node.setTerm(newTerm);
                            logger.info("Node {} elected as new leader for partition {} (term {})",
                                    node.getNodeId(), partition.getPartitionId(), newTerm);
                        }
                    } else {
                        // Other nodes become followers
                        node.setState(NodeState.FOLLOWER);
                        node.setTerm(newTerm);
                    }
                }
            }

            if (newLeader != null) {
                partition.setLeader(newLeader);
                
                // Ensure other nodes are followers
                for (PartitionNode node : nodes) {
                    if (!node.equals(newLeader) && node.getState() != NodeState.OFFLINE) {
                        node.setState(NodeState.FOLLOWER);
                    }
                }
                
                logger.info("Leader election completed for partition {}. New leader: {}",
                        partition.getPartitionId(), newLeader.getNodeId());
            } else {
                logger.error("Leader election failed for partition {}: No healthy nodes available",
                        partition.getPartitionId());
            }

            return newLeader;
        } finally {
            electionLock.unlock();
        }
    }

    /**
     * Forces a specific node to step down as leader.
     */
    public void forceStepDown(Partition partition, PartitionNode node) {
        electionLock.lock();
        try {
            if (node.isLeader()) {
                logger.info("Forcing leader {} to step down in partition {}",
                        node.getNodeId(), partition.getPartitionId());
                node.stepDown();
                electLeader(partition);
            }
        } finally {
            electionLock.unlock();
        }
    }

    /**
     * Gets the current leader for a partition, electing one if necessary.
     */
    public PartitionNode getOrElectLeader(Partition partition) {
        PartitionNode leader = partition.getLeader();
        
        if (leader == null || leader.getState() == NodeState.OFFLINE) {
            return electLeader(partition);
        }
        
        return leader;
    }
}
