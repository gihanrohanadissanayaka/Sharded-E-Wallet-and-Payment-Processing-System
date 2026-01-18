package com.ewallet;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Main application entry point for the Sharded E-Wallet System.
 * 
 * This distributed system demonstrates:
 * - Partitioning (sharding) for scalability
 * - Replication for high availability
 * - Leader election for fault tolerance
 * - Atomic transactions within and across partitions
 */
@SpringBootApplication
@EnableScheduling
public class EWalletApplication {

    public static void main(String[] args) {
        SpringApplication.run(EWalletApplication.class, args);
    }
}
