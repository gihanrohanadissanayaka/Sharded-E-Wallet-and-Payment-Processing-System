package com.ewallet.controller;

import com.ewallet.partition.Partition;
import com.ewallet.partition.PartitionManager;
import com.ewallet.partition.PartitionNode;
import com.ewallet.replication.HeartbeatMonitor;
import com.ewallet.replication.LeaderElection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * REST controller for system administration and monitoring.
 * Provides endpoints for partition and node management.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private static final Logger logger = LoggerFactory.getLogger(AdminController.class);

    private final PartitionManager partitionManager;
    private final LeaderElection leaderElection;
    private final HeartbeatMonitor heartbeatMonitor;

    public AdminController(PartitionManager partitionManager,
                          LeaderElection leaderElection,
                          HeartbeatMonitor heartbeatMonitor) {
        this.partitionManager = partitionManager;
        this.leaderElection = leaderElection;
        this.heartbeatMonitor = heartbeatMonitor;
    }

    /**
     * Gets system status overview.
     * GET /api/admin/status
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getSystemStatus() {
        Map<String, Object> status = new HashMap<>();
        
        status.put("partitionCount", partitionManager.getPartitionCount());
        
        List<Map<String, Object>> partitions = partitionManager.getAllPartitions()
                .stream()
                .map(this::mapPartitionToInfo)
                .collect(Collectors.toList());
        
        status.put("partitions", partitions);
        
        return ResponseEntity.ok(status);
    }

    /**
     * Gets details of a specific partition.
     * GET /api/admin/partitions/{partitionId}
     */
    @GetMapping("/partitions/{partitionId}")
    public ResponseEntity<Map<String, Object>> getPartitionDetails(@PathVariable int partitionId) {
        try {
            Partition partition = partitionManager.getPartition(partitionId);
            return ResponseEntity.ok(mapPartitionToInfo(partition));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Resolves which partition an account belongs to.
     * GET /api/admin/resolve/{accountNumber}
     */
    @GetMapping("/resolve/{accountNumber}")
    public ResponseEntity<Map<String, Object>> resolvePartition(@PathVariable String accountNumber) {
        int partitionId = partitionManager.resolvePartitionId(accountNumber);
        Partition partition = partitionManager.getPartition(partitionId);
        
        Map<String, Object> response = new HashMap<>();
        response.put("accountNumber", accountNumber);
        response.put("partitionId", partitionId);
        response.put("leaderNodeId", partition.getLeader() != null ? 
                partition.getLeader().getNodeId() : null);
        
        return ResponseEntity.ok(response);
    }

    /**
     * Simulates a leader failure for testing.
     * POST /api/admin/partitions/{partitionId}/simulate-failure
     */
    @PostMapping("/partitions/{partitionId}/simulate-failure")
    public ResponseEntity<Map<String, Object>> simulateLeaderFailure(@PathVariable int partitionId) {
        logger.warn("Simulating leader failure for partition {}", partitionId);
        
        try {
            Partition partition = partitionManager.getPartition(partitionId);
            String oldLeaderId = partition.getLeader() != null ? 
                    partition.getLeader().getNodeId() : null;
            
            heartbeatMonitor.simulateLeaderFailure(partitionId);
            
            // Trigger election
            PartitionNode newLeader = leaderElection.electLeader(partition);
            
            Map<String, Object> response = new HashMap<>();
            response.put("partitionId", partitionId);
            response.put("oldLeaderId", oldLeaderId);
            response.put("newLeaderId", newLeader != null ? newLeader.getNodeId() : null);
            response.put("message", "Leader failure simulated and election completed");
            
            return ResponseEntity.ok(response);
            
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Forces a leader election for a partition.
     * POST /api/admin/partitions/{partitionId}/elect
     */
    @PostMapping("/partitions/{partitionId}/elect")
    public ResponseEntity<Map<String, Object>> forceElection(@PathVariable int partitionId) {
        logger.info("Forcing leader election for partition {}", partitionId);
        
        try {
            Partition partition = partitionManager.getPartition(partitionId);
            PartitionNode newLeader = leaderElection.electLeader(partition);
            
            Map<String, Object> response = new HashMap<>();
            response.put("partitionId", partitionId);
            response.put("newLeaderId", newLeader != null ? newLeader.getNodeId() : null);
            response.put("term", newLeader != null ? newLeader.getTerm() : 0);
            
            return ResponseEntity.ok(response);
            
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    private Map<String, Object> mapPartitionToInfo(Partition partition) {
        Map<String, Object> info = new HashMap<>();
        info.put("partitionId", partition.getPartitionId());
        info.put("accountCount", partition.getAllAccounts().size());
        
        PartitionNode leader = partition.getLeader();
        if (leader != null) {
            Map<String, Object> leaderInfo = new HashMap<>();
            leaderInfo.put("nodeId", leader.getNodeId());
            leaderInfo.put("state", leader.getState().name());
            leaderInfo.put("term", leader.getTerm());
            info.put("leader", leaderInfo);
        }
        
        List<Map<String, Object>> nodes = partition.getNodes()
                .stream()
                .map(node -> {
                    Map<String, Object> nodeInfo = new HashMap<>();
                    nodeInfo.put("nodeId", node.getNodeId());
                    nodeInfo.put("state", node.getState().name());
                    nodeInfo.put("term", node.getTerm());
                    nodeInfo.put("lastHeartbeat", node.getLastHeartbeat().toString());
                    return nodeInfo;
                })
                .collect(Collectors.toList());
        
        info.put("nodes", nodes);
        
        return info;
    }
}
