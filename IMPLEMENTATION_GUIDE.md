# Implementation Guide – Sharded E-Wallet System

This document explains **how the system is implemented**, **why design choices were made**, and **how marking criteria are satisfied**.

---

## 1️⃣ Partitioning Strategy (Scalability – 10 Marks)

- The system uses **logical partitions (shards)**.
- Each account belongs to exactly **one partition**.
- Partition assignment is determined using:
  - Hash(accountNumber) % numberOfPartitions
- Clients resolve partitions **before sending requests**.

📌 Justification:
- Enables horizontal scalability
- Prevents cross-partition state conflicts

---

## 2️⃣ Account Creation (Functional – 25 Marks)

- Clerks create accounts via the partition leader
- Account numbers are globally unique
- The assigned partition is immutable

Flow:
1. Clerk requests account creation
2. Partition is resolved
3. Leader validates and creates account
4. Replicas synchronize state

---

## 3️⃣ Balance Inquiry (Read-Your-Writes Consistency)

- Clients resolve partition using account number
- Reads are served by the leader or synced replica
- Ensures **read-your-writes consistency**

📌 Why sufficient:
- Stronger guarantees (linearizability) are not required
- Matches coursework scope

---

## 4️⃣ Within-Partition Transactions (20 Marks)

### Guarantees:
- Atomicity
- FIFO ordering
- Consistency under concurrency

### Implementation:
- Leader processes transactions sequentially
- Incoming transfer requests are placed in a **queue**
- Locks ensure mutual exclusion

Flow:
1. Validate balance
2. Debit sender
3. Credit receiver
4. Replicate changes

---

## 5️⃣ Across-Partition Transactions (15 Marks)

### Challenge:
Maintaining atomicity across multiple partitions

### Solution:
- Two-phase coordination (simplified)
- Source partition initiates transfer
- Destination partition confirms credit
- Commit only if both succeed

Failure handling:
- Rollback on partial failure
- No dirty writes

📌 Justification:
- Preserves atomicity
- Prevents inconsistent balances

---

## 6️⃣ High Availability (15 Marks)

- Each partition has **≥ 3 replicas**
- One leader per partition
- Replicas can serve reads
- Writes go through the leader

---

## 7️⃣ Fault Tolerance & Leader Election (15 Marks)

### Failure Handling:
- Heartbeat mechanism detects leader failure
- New leader elected from replicas
- System continues serving requests

📌 Not in scope:
- Entire partition failure
- Network-wide outages

---

## 8️⃣ Concurrency & Ordering

- First-come-first-served ordering enforced
- Transaction queues guarantee fairness
- Locks prevent race conditions

---

## 9️⃣ Testing Strategy

- Concurrent transfers
- Leader failure simulation
- Cross-partition transaction validation
- Read-your-write verification

---

## 🔟 Summary

This implementation demonstrates:
- Distributed coordination
- Correctness-first system design
- Practical fault tolerance
- Alignment with all coursework requirements
