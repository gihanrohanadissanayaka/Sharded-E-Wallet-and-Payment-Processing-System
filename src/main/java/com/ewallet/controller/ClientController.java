package com.ewallet.controller;

import com.ewallet.domain.Transaction;
import com.ewallet.dto.BalanceResponse;
import com.ewallet.dto.TransactionResponse;
import com.ewallet.dto.TransferRequest;
import com.ewallet.service.BalanceService;
import com.ewallet.transaction.TransactionService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * REST controller for Client operations.
 * Clients can query balances and perform fund transfers.
 */
@RestController
@RequestMapping("/api/client")
public class ClientController {

    private static final Logger logger = LoggerFactory.getLogger(ClientController.class);

    private final BalanceService balanceService;
    private final TransactionService transactionService;

    public ClientController(BalanceService balanceService, TransactionService transactionService) {
        this.balanceService = balanceService;
        this.transactionService = transactionService;
    }

    /**
     * Gets balance for an account.
     * GET /api/client/balance/{accountNumber}
     */
    @GetMapping("/balance/{accountNumber}")
    public ResponseEntity<BalanceResponse> getBalance(@PathVariable String accountNumber) {
        logger.debug("Client querying balance for: {}", accountNumber);
        
        try {
            BalanceService.AccountBalanceInfo info = balanceService.getBalanceInfo(accountNumber);
            
            BalanceResponse response = new BalanceResponse(
                    info.getAccountNumber(),
                    info.getBalance(),
                    info.getPartitionId(),
                    info.getLeaderNodeId()
            );
            
            return ResponseEntity.ok(response);
            
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Performs a fund transfer between accounts.
     * POST /api/client/transfer
     */
    @PostMapping("/transfer")
    public ResponseEntity<TransactionResponse> transfer(@Valid @RequestBody TransferRequest request) {
        logger.info("Client initiating transfer: {} -> {}, amount: {}",
                request.getSourceAccountNumber(),
                request.getDestinationAccountNumber(),
                request.getAmount());
        
        try {
            Transaction transaction = transactionService.transfer(
                    request.getSourceAccountNumber(),
                    request.getDestinationAccountNumber(),
                    request.getAmount()
            );
            
            TransactionResponse response = mapToResponse(transaction);
            
            if (transaction.getStatus().name().contains("FAILED") || 
                transaction.getStatus().name().contains("ROLLED_BACK")) {
                return ResponseEntity.badRequest().body(response);
            }
            
            return ResponseEntity.ok(response);
            
        } catch (IllegalArgumentException e) {
            logger.warn("Transfer failed: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Gets transaction history for an account.
     * GET /api/client/transactions/{accountNumber}
     */
    @GetMapping("/transactions/{accountNumber}")
    public ResponseEntity<List<TransactionResponse>> getTransactionHistory(
            @PathVariable String accountNumber) {
        logger.debug("Client querying transactions for: {}", accountNumber);
        
        List<TransactionResponse> transactions = transactionService
                .getTransactionsForAccount(accountNumber)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
        
        return ResponseEntity.ok(transactions);
    }

    /**
     * Gets all transaction history.
     * GET /api/client/transactions
     */
    @GetMapping("/transactions")
    public ResponseEntity<List<TransactionResponse>> getAllTransactions() {
        logger.debug("Client querying all transactions");
        
        List<TransactionResponse> transactions = transactionService
                .getTransactionHistory()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
        
        return ResponseEntity.ok(transactions);
    }

    private TransactionResponse mapToResponse(Transaction transaction) {
        return new TransactionResponse(
                transaction.getTransactionId(),
                transaction.getSourceAccountNumber(),
                transaction.getDestinationAccountNumber(),
                transaction.getAmount(),
                transaction.getType(),
                transaction.getStatus(),
                transaction.getCreatedAt(),
                transaction.getCompletedAt(),
                transaction.getFailureReason()
        );
    }
}
