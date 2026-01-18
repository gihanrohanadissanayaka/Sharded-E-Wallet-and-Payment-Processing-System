package com.ewallet.dto;

import java.math.BigDecimal;

/**
 * Response DTO for balance inquiries.
 */
public class BalanceResponse {

    private String accountNumber;
    private BigDecimal balance;
    private int partitionId;
    private String leaderNodeId;

    public BalanceResponse() {}

    public BalanceResponse(String accountNumber, BigDecimal balance, int partitionId, String leaderNodeId) {
        this.accountNumber = accountNumber;
        this.balance = balance;
        this.partitionId = partitionId;
        this.leaderNodeId = leaderNodeId;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }

    public int getPartitionId() {
        return partitionId;
    }

    public void setPartitionId(int partitionId) {
        this.partitionId = partitionId;
    }

    public String getLeaderNodeId() {
        return leaderNodeId;
    }

    public void setLeaderNodeId(String leaderNodeId) {
        this.leaderNodeId = leaderNodeId;
    }
}
