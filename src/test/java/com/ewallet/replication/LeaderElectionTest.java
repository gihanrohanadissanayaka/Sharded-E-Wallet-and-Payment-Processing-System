package com.ewallet.replication;

import com.ewallet.partition.NodeState;
import com.ewallet.partition.Partition;
import com.ewallet.partition.PartitionNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for LeaderElection - leader election and failover.
 */
class LeaderElectionTest {

    private LeaderElection leaderElection;
    private Partition partition;

    @BeforeEach
    void setUp() {
        leaderElection = new LeaderElection();
        partition = new Partition(0, 3);
    }

    @Test
    void shouldHaveInitialLeader() {
        assertNotNull(partition.getLeader());
        assertTrue(partition.getLeader().isLeader());
    }

    @Test
    void shouldElectNewLeaderWhenCurrentFails() {
        PartitionNode oldLeader = partition.getLeader();
        String oldLeaderId = oldLeader.getNodeId();
        
        // Simulate leader failure
        oldLeader.setState(NodeState.OFFLINE);
        
        // Trigger election
        PartitionNode newLeader = leaderElection.electLeader(partition);
        
        assertNotNull(newLeader);
        assertTrue(newLeader.isLeader());
        assertNotEquals(oldLeaderId, newLeader.getNodeId());
    }

    @Test
    void shouldIncrementTermOnElection() {
        long initialTerm = partition.getLeader().getTerm();
        
        // Fail current leader
        partition.getLeader().setState(NodeState.OFFLINE);
        
        // Elect new leader
        PartitionNode newLeader = leaderElection.electLeader(partition);
        
        assertTrue(newLeader.getTerm() > initialTerm);
    }

    @Test
    void shouldMakeOtherNodesFollowers() {
        leaderElection.electLeader(partition);
        
        int leaderCount = 0;
        int followerCount = 0;
        
        for (PartitionNode node : partition.getNodes()) {
            if (node.getState() == NodeState.LEADER) leaderCount++;
            if (node.getState() == NodeState.FOLLOWER) followerCount++;
        }
        
        assertEquals(1, leaderCount, "Should have exactly one leader");
        assertEquals(2, followerCount, "Should have two followers");
    }

    @Test
    void shouldHandleAllNodesOffline() {
        // Make all nodes offline
        for (PartitionNode node : partition.getNodes()) {
            node.setState(NodeState.OFFLINE);
        }
        
        PartitionNode newLeader = leaderElection.electLeader(partition);
        
        assertNull(newLeader, "Should return null when no healthy nodes available");
    }

    @Test
    void shouldGetOrElectLeader() {
        // When leader exists
        PartitionNode leader = leaderElection.getOrElectLeader(partition);
        assertNotNull(leader);
        assertTrue(leader.isLeader());
        
        // When leader is offline
        leader.setState(NodeState.OFFLINE);
        PartitionNode newLeader = leaderElection.getOrElectLeader(partition);
        
        assertNotNull(newLeader);
        assertTrue(newLeader.isLeader());
    }

    @Test
    void shouldForceStepDown() {
        PartitionNode leader = partition.getLeader();
        String oldLeaderId = leader.getNodeId();
        
        leaderElection.forceStepDown(partition, leader);
        
        // Old leader should not be leader anymore
        assertFalse(leader.isLeader());
        
        // New leader should be elected
        assertNotNull(partition.getLeader());
        assertNotEquals(oldLeaderId, partition.getLeader().getNodeId());
    }
}
