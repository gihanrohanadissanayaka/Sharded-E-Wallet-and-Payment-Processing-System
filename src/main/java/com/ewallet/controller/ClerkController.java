package com.ewallet.controller;

import com.ewallet.domain.Account;
import com.ewallet.dto.AccountResponse;
import com.ewallet.dto.BalanceResponse;
import com.ewallet.dto.CreateAccountRequest;
import com.ewallet.service.AccountService;
import com.ewallet.service.BalanceService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * REST controller for Clerk operations.
 * Clerks can create accounts and query balances.
 */
@RestController
@RequestMapping("/api/clerk")
public class ClerkController {

    private static final Logger logger = LoggerFactory.getLogger(ClerkController.class);

    private final AccountService accountService;
    private final BalanceService balanceService;

    public ClerkController(AccountService accountService, BalanceService balanceService) {
        this.accountService = accountService;
        this.balanceService = balanceService;
    }

    /**
     * Creates a new account.
     * POST /api/clerk/accounts
     */
    @PostMapping("/accounts")
    public ResponseEntity<AccountResponse> createAccount(@Valid @RequestBody CreateAccountRequest request) {
        logger.info("Clerk creating account: {}", request.getAccountNumber());
        
        try {
            Account account = accountService.createAccount(
                    request.getAccountNumber(), 
                    request.getInitialBalance()
            );
            
            AccountResponse response = mapToResponse(account);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
            
        } catch (IllegalArgumentException e) {
            logger.warn("Failed to create account: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Gets account details.
     * GET /api/clerk/accounts/{accountNumber}
     */
    @GetMapping("/accounts/{accountNumber}")
    public ResponseEntity<AccountResponse> getAccount(@PathVariable String accountNumber) {
        logger.debug("Clerk querying account: {}", accountNumber);
        
        return accountService.getAccount(accountNumber)
                .map(account -> ResponseEntity.ok(mapToResponse(account)))
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Gets balance for an account.
     * GET /api/clerk/balance/{accountNumber}
     */
    @GetMapping("/balance/{accountNumber}")
    public ResponseEntity<BalanceResponse> getBalance(@PathVariable String accountNumber) {
        logger.debug("Clerk querying balance for: {}", accountNumber);
        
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
     * Lists all accounts.
     * GET /api/clerk/accounts
     */
    @GetMapping("/accounts")
    public ResponseEntity<List<AccountResponse>> getAllAccounts() {
        logger.debug("Clerk listing all accounts");
        
        List<AccountResponse> accounts = accountService.getAllAccounts()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
        
        return ResponseEntity.ok(accounts);
    }

    /**
     * Lists accounts in a specific partition.
     * GET /api/clerk/partitions/{partitionId}/accounts
     */
    @GetMapping("/partitions/{partitionId}/accounts")
    public ResponseEntity<List<AccountResponse>> getAccountsInPartition(@PathVariable int partitionId) {
        logger.debug("Clerk listing accounts in partition: {}", partitionId);
        
        try {
            List<AccountResponse> accounts = accountService.getAccountsInPartition(partitionId)
                    .stream()
                    .map(this::mapToResponse)
                    .collect(Collectors.toList());
            
            return ResponseEntity.ok(accounts);
            
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    private AccountResponse mapToResponse(Account account) {
        return new AccountResponse(
                account.getAccountNumber(),
                account.getBalance(),
                account.getPartitionId(),
                account.getCreatedAt(),
                account.getLastModified(),
                account.getVersion()
        );
    }
}
