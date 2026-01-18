# Sharded E-Wallet & Payment Processing System

## MSc Advanced Software Engineering – Distributed Systems Coursework

This project implements a **Sharded E-Wallet and Payment Processing System** designed to demonstrate core distributed systems concepts such as **partitioning, replication, leader election, atomic transactions, consistency, and fault tolerance**.

The system allows clients and clerks to create accounts, query balances, and perform atomic fund transfers both **within partitions and across partitions**, while preserving correctness and availability.

---

## 🎯 Objectives

- Design a **scalable distributed system** using logical partitions (shards)
- Ensure **atomicity and consistency** of financial transactions
- Implement **high availability** using replication and leader-based coordination
- Handle **fault tolerance** through leader election
- Support **partition resolution** for balance queries and transfers

---

## 👥 Actors

### Clients (Readers/Writers)
- Query account balances
- Transfer money between accounts

### Clerks
- Query balances
- Create new accounts

---

## 🧩 System Architecture

### Key Concepts
- **Partitions (Shards):**  
  Logical grouping of accounts. Each account belongs to exactly one partition.
- **Replication:**  
  Each partition is replicated with **≥ 3 nodes** to ensure high availability.
- **Leader-based Coordination:**  
  Each partition elects a leader responsible for processing writes.
- **Atomic Transactions:**  
  Transfers are atomic, consistent, and ordered (FIFO).

---

## ⚙️ Functional Features

- Unique account creation across partitions
- Balance inquiry with *read-your-writes* consistency
- Fund transfers:
  - Within a partition
  - Across partitions (atomic)
- Partition resolution by account number

---

## 🛡️ Non-Functional Guarantees

- High Availability via replication
- Fault tolerance with automatic leader election
- Consistency and correctness under concurrent access
- Scalability with multiple partitions

---

## 🧪 Technologies Used

> Candidates are free to choose technologies.  
Example stack for this implementation:

- Backend: Node.js / Java Spring / Go (configurable)
- Communication: REST / gRPC
- Concurrency: Locks / Queues
- Coordination: Leader election logic
- Storage: In-memory / persistent store (optional)

---

## 📊 Marking Scheme Alignment

| Category | Coverage |
|--------|---------|
| Functional Requirements | ✅ |
| High Availability | ✅ |
| Within-Partition Consistency | ✅ |
| Across-Partition Transactions | ✅ |
| Fault Tolerance | ✅ |
| Partition Resolution | ✅ |

---

## 🚀 How to Run

See [IMPLEMENTATION_GUIDE.md](./IMPLEMENTATION_GUIDE.md) for setup and execution steps.

---

## 📘 Notes

- Regional failures are intentionally **out of scope**
- Account migration between partitions is **not supported**
- Designed for clarity and correctness over production optimization
