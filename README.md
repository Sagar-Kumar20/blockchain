# Blockchain Supply Chain Management System (ChainTrack v2.0)

A Java 17 desktop application that records every step of a product's journey — **Manufacturer -> Distributor -> Retailer -> Consumer** — on an immutable, cryptographically verified **blockchain**. Each custody event is digitally signed with **ECDSA (`SHA256withECDSA` / `secp256r1`)**, linked to the previous block by its **SHA-256 hash**, and secured with **parallel proof-of-work mining**, so any unauthorized modification is detected immediately.

Built with **Java 17**, **Java Swing**, **MySQL 8.0**, **JDBC**, **Apache Maven**, and **JUnit 5**.

---

## Table of Contents
- [What's New in v2.0 (Review Improvements)](#-whats-new-in-v20-review-improvements)
- [What the Project Does](#-what-the-project-does)
- [How the Blockchain Works](#-how-the-blockchain-works)
- [Features](#-features)
- [Screenshots](#-screenshots)
- [Tech Stack](#-tech-stack)
- [Architecture](#-architecture)
- [Project Structure](#-project-structure)
- [Performance & Benchmark Results](#-performance--benchmark-results)
- [Java Concepts Implemented (Rubric Mapping)](#-java-concepts-implemented-rubric-mapping)
- [Requirements](#-requirements)
- [Setup & Deployment Guide](#-setup--deployment-guide)
- [Running Tests & Verification](#-running-tests--verification)
- [Supply-Chain Rules](#-supply-chain-rules)
- [Database Schema & Indexes](#-database-schema--indexes)
- [Troubleshooting](#-troubleshooting)
- [Known Limitations](#-known-limitations)

---

## What's New in v2.0 (Review Improvements)

| Area | Implemented Solution |
|---|---|
| **Automated Testing** | Added JUnit 5 suite (`test/`) covering block hashing (`BlockHashingTest`), parallel PoW mining (`ParallelMinerTest`), full-chain & signature validation (`ChainValidatorTest`), invalid product state transitions (`ProductStateTransitionTest`), concurrent transactions (`ConcurrentTransactionTest`), and security/error handling (`SecurityAndErrorHandlingTest`). |
| **Database Configuration** | Removed tracked `src/db.properties` and machine-specific JDBC driver paths. Added layered external config (`AppConfig`: environment variables -> JVM system properties -> external `config/db.properties`) with `.env.example` and `config/db.properties.example`. Managed MySQL Connector/J via Maven `pom.xml`. |
| **Security** | Added per-participant **ECDSA (`secp256r1`)** digital signatures on every supply-chain transaction, **AES-256-GCM** encrypted private key storage (`SignatureUtil`), **PBKDF2WithHmacSHA256** (65,536 iterations) password hashing (`PasswordUtil`), removed hardcoded admin credentials from UI/SQL, and isolated the **Tamper Simulator** to `dev-src/` (strictly excluded from production JARs). |
| **Error Handling & Logging** | Added zero-dependency structured JSON logging (`AppLogger`) writing to console and rotating `logs/chaintrack-%g.log` files, plus consistent SQL error classification via `DatabaseErrorCode`, `DatabaseException`, and `DatabaseExceptionMapper`. |
| **Performance** | Added composite and covering database indexes in `sql/01_schema.sql` across `users`, `products`, and `blocks`, and built `ChainValidationBenchmark` to measure full-chain validation throughput from 10 to 500+ signed blocks. |
| **Deployment & CI** | Added reproducible database initialization (`sql/01_schema.sql`, `scripts/init_db.ps1`), CLI `AdminBootstrap`, `docs/SETUP.md`, and a GitHub Actions workflow (`.github/workflows/ci.yml`) that compiles, runs JUnit tests, audits the production JAR for excluded dev classes and hardcoded secrets/paths, and executes a benchmark smoke test. |

---

## What the Project Does

Counterfeit medicines, fake electronics, and mislabelled goods enter markets when custody history cannot be cryptographically proven. In ChainTrack:

1. A **Manufacturer** registers a product -> a signed *Product Created* block is mined.
2. It is **shipped** to an approved Distributor -> a signed *Shipped* block is mined.
3. The Distributor **confirms receipt** -> a signed *Received* block is mined.
4. The Distributor ships to an approved **Retailer**, who confirms receipt.
5. The Retailer **sells** it to a consumer -> a signed *Sold* block completes the lifecycle.

Anyone — even a customer without an account — can enter a **Product ID** on the login screen to inspect the complete verified custody trail and receive an **AUTHENTIC / TAMPERED** verdict.

---

## How the Blockchain Works

Each block contains:

| Field | Meaning |
|---|---|
| `index` | Sequential position in the chain (genesis = 0) |
| `timestamp` | Epoch milliseconds when the block was created |
| `transaction` | Product ID, event type, from/to parties, location, remarks, signer public key, ECDSA signature |
| `previousHash` | SHA-256 hash of the preceding block (the cryptographic chain link) |
| `nonce` | Proof-of-work counter found during parallel mining |
| `hash` | SHA-256 digest of the header, nonce, transaction payload, and digital signature |

**Mining (Proof-of-Work):** `ParallelMiner` searches nonces across multiple worker threads (`ExecutorService`, `AtomicBoolean`, `AtomicReference`, `LongAdder`) until the SHA-256 hash starts with `0000` (difficulty 4).

**Validation (`ChainValidator`)** verifies five rules across every block in parallel:
1. Block `index` matches its exact position (`0, 1, 2 ...`).
2. Stored `hash` equals `calculateHash()` (**data integrity**).
3. `hash` meets the required leading-zero target (**proof-of-work**).
4. `previousHash` equals the previous block's hash (**chain linkage**).
5. Non-genesis transactions carry a valid **ECDSA digital signature** verified against the signer's public key (**authenticity & non-repudiation**).

While the ledger is invalid, **all new transactions are blocked** (`ChainTamperedException`) until forensic recovery is completed.

---

## Features

### Manufacturer
- Register new products (name, category, batch number, site) -> signed and mined block with nonce and hash
- Ship held products to an approved **Distributor**

### Distributor
- Confirm receipt of incoming shipments
- Ship received products to an approved **Retailer**

### Retailer
- Confirm receipt of incoming shipments
- **Sell to consumer** -> records the final signed block of the product's journey

### All Participants
- Live dashboard with real-time counters and clock
- My Products view (filter, search, print)
- Track / Verify any product, Blockchain Explorer with block-level hash and ECDSA signature checks
- Change password (PBKDF2WithHmacSHA256)

### Network Admin
- Live dashboard: participants, pending approvals, products, blocks, and status breakdown
- **Automatic ledger audit every 30 seconds** on a background `ScheduledExecutorService`
- Approve, block, or unblock participants
- All Products and Blockchain Explorer (invalid blocks highlighted in red)
- **Tamper Simulator (Dev Profile Only):** Moved to `dev-src/` and excluded from production builds; only available when explicitly compiled with `mvn -Pdev` and `CHAINTRACK_ENV=development` + `CHAINTRACK_ENABLE_TAMPER_SIMULATOR=true`

### Public (No Login Required)
- **Verify a Product** directly from the login screen

---

## Screenshots

| Login | Admin Dashboard |
|---|---|
| ![](screenshots/login.png) | ![](screenshots/admin_dashboard.png) |

| Verified Product | Tampered Product |
|---|---|
| ![](screenshots/track_authentic.png) | ![](screenshots/track_tampered.png) |

| Blockchain Explorer | Tamper Detected on Dashboard |
|---|---|
| ![](screenshots/blockchain_explorer.png) | ![](screenshots/admin_tamper_detected.png) |

| Manufacturer Dashboard | Ship Product |
|---|---|
| ![](screenshots/manufacturer_dashboard.png) | ![](screenshots/ship_product.png) |

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| GUI | Java Swing / AWT (custom Java2D header, logo, splash screen, journey timeline) |
| Cryptography | SHA-256 (`MessageDigest`), ECDSA (`SHA256withECDSA` / `secp256r1`), AES-256-GCM key wrapping, PBKDF2WithHmacSHA256 |
| Database | MySQL 8.0 + JDBC (`mysql-connector-j`) |
| Build & Testing | Apache Maven, JUnit 5 (`junit-jupiter`), GitHub Actions CI |
| Logging | Structured JSON logging via `java.util.logging` (`AppLogger`) |

---

## Architecture

```
+----------------------------------------------------------+
| UI Layer (ui)                              Swing Windows |
+----------------------------+-----------------------------+
                             |
+----------------------------v-----------------------------+
| Service Layer (service)                                  |
| BlockchainService, SupplyChainStateMachine,              |
| ProductLockManager, ProductIdGenerator                   |
+-------------+-----------------------------+--------------+
              |                             |
+-------------v-------------+ +-------------v--------------+
| Blockchain & Security     | | DAO Layer (dao)            |
| Block, ParallelMiner,     | | GenericDAO<T,K>, UserDAO,  |
| ChainValidator, HashUtil, | | ParticipantDAO, ProductDAO,|
| SignatureUtil, PasswordUtil| | BlockDAO, ReportDAO        |
+---------------------------+ +-------------+--------------+
                                            | JDBC + AppConfig
                              +-------------v--------------+
                              | DBConnection (Singleton)   |
                              | DatabaseExceptionMapper    |
                              | -> MySQL supply_chain_db   |
                              +----------------------------+
```

---

## Project Structure

```
Blockchain-Supply-Chain-System/
├── pom.xml                          Maven build (prod excludes dev-src/; optional -Pdev profile)
├── .env.example                     Environment variable template (no real secrets)
├── config/
│   └── db.properties.example        External DB config template
├── sql/
│   ├── 01_schema.sql                Production schema + indexes (no hardcoded credentials)
│   └── dev_tamper_log.sql           Dev-only tamper simulator table
├── scripts/
│   └── init_db.ps1                  Reproducible DB setup + least-privilege user + AdminBootstrap
├── docs/
│   └── SETUP.md                     Detailed deployment, env configuration & benchmark notes
├── .github/workflows/
│   └── ci.yml                       Automated build, JUnit 5 tests, prod JAR & security checks
├── dev-src/                         Excluded from production builds (Tamper Simulator only)
│   └── blockchain/supplychain/      TamperSimulatorFrame, TamperDAO, TamperField, TamperRecord
├── src/blockchain/supplychain/
│   ├── Main.java
│   ├── config/                      AppConfig (env -> sysprop -> external file)
│   ├── cli/                         AdminBootstrap (creates initial admin from env vars)
│   ├── benchmark/                   ChainValidationBenchmark (1-thread vs N-thread scaling)
│   ├── blockchain/                  Hashable, Block, ParallelMiner, MiningResult, ChainValidator, ValidationReport
│   ├── model/                       Person, Admin, Product, SupplyChainTransaction, DashboardStats, enums
│   ├── participant/                 Participant, Manufacturer, Distributor, Retailer, ParticipantFactory
│   ├── service/                     BlockchainService, SupplyChainStateMachine, ProductLockManager,
│   │                                ProductIdGenerator, ProductVerification, TransactionWork<T>
│   ├── dao/                         GenericDAO<T,K>, UserDAO, ParticipantDAO, ProductDAO, BlockDAO, ReportDAO
│   ├── db/                          DBConnection (thread-safe Singleton)
│   ├── exception/                   SupplyChainException, DatabaseErrorCode, DatabaseException,
│   │                                DatabaseExceptionMapper, ChainTamperedException + domain exceptions
│   ├── util/                        AppLogger, SignatureUtil, PasswordUtil, HashUtil, Validator,
│   │                                BackgroundTask, TableModelBuilder, MessageUtil, DateUtil
│   └── ui/                          Swing frames, renderers, theme, and Java2D panels
└── test/blockchain/supplychain/
    ├── blockchain/                  BlockHashingTest, ParallelMinerTest, ChainValidatorTest
    ├── service/                     ProductStateTransitionTest, ConcurrentTransactionTest
    └── util/                        SecurityAndErrorHandlingTest
```

---

## Performance & Benchmark Results

Full-chain validation (`ChainValidator.validate`) verifies **SHA-256 hash integrity, proof-of-work, previous-hash linkage, and ECDSA digital signatures** on every block. Measured via `ChainValidationBenchmark`:

| Blocks | 1-Thread (ms) | N-Thread (ms) | Speedup | Throughput (blocks/sec) |
|---:|---:|---:|---:|---:|
| 10 | 15.32 | 8.18 | 1.87x | 1,222.2 |
| 50 | 61.17 | 20.78 | 2.94x | 2,405.9 |
| 100 | 101.24 | 32.38 | 3.13x | 3,088.5 |
| 250 | 236.20 | 92.75 | 2.55x | 2,695.4 |
| 500 | 493.52 | 207.01 | 2.38x | 2,415.4 |

Run the benchmark locally anytime:
```powershell
java -cp target\classes blockchain.supplychain.benchmark.ChainValidationBenchmark
```

---

## Java Concepts Implemented (Rubric Mapping)

- **OOP (Inheritance, Polymorphism, Abstraction, Interfaces, Exceptions):** `Person -> Admin / Participant -> Manufacturer / Distributor / Retailer`, `BaseFrame`, `CustodyActionFrame` template method, `Hashable` and `GenericDAO<T,K>` default methods, `SupplyChainStateMachine`, and typed domain/database exceptions (`DatabaseExceptionMapper`, `ChainTamperedException`).
- **Collections & Generics:** `GenericDAO<T,K>`, generic methods (`inTransaction<T>`, `BackgroundTask.run<T>`, `TableModelBuilder.build<T>`), `TreeMap`, `EnumMap`, `ConcurrentHashMap`, `Optional<T>`, unmodifiable views, and Streams.
- **Multithreading & Synchronization:** `ExecutorService`, `Callable`, `Future`, `ScheduledExecutorService`, `AtomicBoolean`, `AtomicReference`, `LongAdder`, `ThreadLocal<MessageDigest>`, `SwingWorker`, ordered `synchronized` locks (product lock -> chain lock), and MySQL `SELECT ... FOR UPDATE` row locking.
- **JDBC & Database Engineering:** Parameterized `PreparedStatement` queries, multi-table ACID transactions (`commit`/`rollback`), composite indexes, and structured SQL error mapping.

---

## Requirements

| Software | Version |
|---|---|
| JDK | 17+ |
| Apache Maven | 3.9+ |
| MySQL Server | 8.0+ |

---

## Setup & Deployment Guide

For full deployment instructions, see [`docs/SETUP.md`](docs/SETUP.md).

### 1. Set Environment Variables (PowerShell)
Copy `.env.example` as a reference and set your credentials (never commit `.env` or `config/db.properties`):

```powershell
$env:CHAINTRACK_DB_URL = "jdbc:mysql://localhost:3306/supply_chain_db?useSSL=false&allowPublicKeyRetrieval=true"
$env:CHAINTRACK_DB_USER = "scmuser"
$env:CHAINTRACK_DB_PASSWORD = "YourStrongDbPassword!"
$env:CHAINTRACK_KEY_SECRET = "YourStrong32CharKeyWrappingSecret!"
$env:CHAINTRACK_ADMIN_USER = "admin"
$env:CHAINTRACK_ADMIN_PASSWORD = "YourStrongAdminPassword!"
```

### 2. Initialize the Database & Bootstrap Admin
Run the reproducible init script (or execute `sql/01_schema.sql` in MySQL Workbench and create the least-privilege MySQL user):

```powershell
.\scripts\init_db.ps1
```

If you applied `sql/01_schema.sql` manually in MySQL Workbench, run only the admin bootstrap:
```powershell
mvn -q compile exec:java "-Dexec.mainClass=blockchain.supplychain.cli.AdminBootstrap"
```

### 3. Launch the Application
```powershell
mvn exec:java "-Dexec.mainClass=blockchain.supplychain.Main"
```
On first startup, the splash screen mines the **Genesis Block (#0)** and opens the Login window.

---

## Running Tests & Verification

```powershell
# Compile, run all JUnit 5 tests, and package the production JAR
mvn clean verify

# Verify production JAR contains no Tamper Simulator classes
jar tf targetlockchain-supply-chain-system-2.0.0.jar | Select-String -Pattern "TamperSimulator|TamperDAO|TamperField|TamperRecord"

# Run full-chain validation scaling benchmark
java -cp target\classes blockchain.supplychain.benchmark.ChainValidationBenchmark
```

---

## Supply-Chain Rules

| Rule | Enforced By |
|---|---|
| Only an active Manufacturer can register products | `SupplyChainStateMachine.validateCreate()` |
| Manufacturer ships only to Distributor; Distributor only to Retailer | `Participant.getAllowedReceiverRole()` |
| Retailers sell to consumers and cannot ship further | `canShip()` / `canSellToConsumer()` |
| Only the current owner can ship or sell a product | `SupplyChainStateMachine` |
| Only the addressed pending receiver can confirm receipt | `SupplyChainStateMachine.validateReceive()` |
| In-transit or already-sold products cannot be shipped again | `InvalidStateTransitionException` |
| Every non-genesis transaction must carry a valid ECDSA signature | `SignatureUtil` + `ChainValidator` |
| New blocks are blocked if chain integrity fails | `ChainTamperedException` |

---

## Database Schema & Indexes

| Table | Key Columns & Indexes |
|---|---|
| `users` | `user_id` (PK), `username` (UNIQUE), `password_hash` (`VARCHAR(128)` PBKDF2), `salt`, `role`, `status`, `public_key`, `encrypted_private_key`, `key_iv`. Indexes: `idx_users_username_role`, `idx_users_role_status`, `idx_users_created_at`. |
| `products` | `product_id` (PK), `name`, `category`, `batch_no`, `manufacturer_id` (FK), `current_owner_id` (FK), `pending_receiver_id` (FK), `status`. Indexes: `idx_prod_manufacturer`, `idx_prod_owner_created`, `idx_prod_receiver_status`, `idx_prod_status`, `idx_prod_created_at`. |
| `blocks` | `block_index` (PK), `timestamp_ms`, `previous_hash`, `hash` (UNIQUE `uq_block_hash`), `nonce`, `difficulty`, `product_id` (FK), `txn_type`, `from_id`, `to_id`, `location`, `remarks`, `signer_public_key`, `signature`. Indexes: `idx_block_product_index`, `idx_block_txn_type`, `idx_block_timestamp`, `idx_block_from_to`. |
| `chain_state` | Single row (`last_index`, `last_hash`) locked via `SELECT ... FOR UPDATE` to prevent forks. |

---

## Troubleshooting

| Symptom / Error | Fix |
|---|---|
| *Database credentials are missing* | Export `CHAINTRACK_DB_USER` and `CHAINTRACK_DB_PASSWORD` or create `config/db.properties` from `config/db.properties.example`. |
| *CHAINTRACK_KEY_SECRET must be set* | Export `CHAINTRACK_KEY_SECRET` (at least 16 characters) before running `AdminBootstrap` or the application. |
| *Could not connect to the database* | Ensure the MySQL service is running and matches `CHAINTRACK_DB_URL`. |
| *Database schema is out of date* | Run `sql/01_schema.sql` against `supply_chain_db`. |
| *Invalid username, password or role* | Verify the **Login As** dropdown matches the user role and that `AdminBootstrap` was executed. |
| *Blockchain integrity check FAILED* | Inspect invalid blocks in **Blockchain Explorer** and check JSON logs in `logs/chaintrack-0.log`. |

---

## Known Limitations
- Single-node blockchain persisted in MySQL (no distributed peer-to-peer consensus protocol across multiple independent servers).
- Proof-of-work difficulty defaults to `4` so local mining stays interactive on desktop hardware.
- Private signing keys are managed centrally with AES-256-GCM encryption rather than hardware security modules (HSM) or client-side wallets.

---

## License
For educational and academic use.
