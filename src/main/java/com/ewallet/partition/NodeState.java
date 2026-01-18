package com.ewallet.partition;

/**
 * Represents the state of a partition node (leader or follower).
 */
public enum NodeState {
    LEADER,     // This node is the leader for the partition
    FOLLOWER,   // This node is a follower
    CANDIDATE,  // This node is a candidate during election
    OFFLINE     // This node is offline
}
