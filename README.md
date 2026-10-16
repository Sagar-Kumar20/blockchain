# ⛓️ Blockchain Supply Chain Management System (ChainTrack)

A Java desktop application that records every step of a product's journey —
**Manufacturer → Distributor → Retailer → Consumer** — on a **blockchain**.
Each event is stored in a block that is linked to the previous block by its
SHA-256 hash and secured with **proof-of-work mining**, so any later change to
the data is detected immediately.

Built with **Java Swing**, **MySQL** and **JDBC** as a NetBeans (Ant) project.

---

## 📋 Table of Contents
- [What the Project Does](#-what-the-project-does)
- [How the Blockchain Works](#-how-the-blockchain-works)
- [Features](#-features)
- [Screenshots](#-screenshots)
- [Tech Stack](#-tech-stack)
- [Architecture](#-architecture)
- [Project Structure](#-project-structure)
- [Java Concepts Implemented (Rubric Mapping)](#-java-concepts-implemented-rubric-mapping)
- [Requirements](#-requirements)
- [Setup Guide](#-setup-guide)
- [How to Run](#-how-to-run)
- [Default Login](#-default-login)
- [Demo Flow](#-demo-flow)
- [Supply-Chain Rules](#-supply-chain-rules)
- [Database Schema](#-database-schema)
- [Troubleshooting](#-troubleshooting)
- [Known Limitations](#-known-limitations)

---

## 🎯 What the Project Does

Fake medicines, counterfeit electronics and mislabelled food usually enter the
market because nobody can prove where a product really came from. In this
system:

1. A **Manufacturer** registers a product → a *Product Created* block is mined.
2. It is **shipped** to a Distributor → a *Shipped* block.
3. The Distributor **confirms receipt** → a *Received* block.
4. The same happens from Distributor to **Retailer**.
5. The Retailer **sells** it to a consumer → a *Sold* block.

Anyone — even a customer without an account — can enter the **Product ID** on
the login screen and see the complete, verified history, plus a clear
**AUTHENTIC / TAMPERED** verdict.

---

## 🔗 How the Blockchain Works

Each block contains:

| Field | Meaning |
|---|---|
| `index` | Position in the chain (genesis = 0) |
| `timestamp` | When the block was created |
| `transaction` | Product ID, event type, from, to, location, remarks |
| `previousHash` | Hash of the previous block — this is the **chain** |
| `nonce` | Number found by mining |
| `hash` | SHA-256 of everything above |

**Mining (proof-of-work):** the program tries nonce = 0, 1, 2, … until the hash
starts with `0000` (difficulty 4, about 65,000 attempts on average). Several
threads search in parallel.

**Validation** checks every block for four things:
1. the index is correct;
2. the stored hash equals the recalculated hash (**data not changed**);
3. the hash starts with the required zeros (**proof-of-work**);
4. `previousHash` equals the previous block's hash (**chain not broken**).

**Why tampering is caught:**
- Change a block's data → its recalculated hash no longer matches → *DATA MODIFIED*.
- Also rewrite that block's hash → it no longer starts with `0000` *and* the next
  block's `previousHash` no longer matches → *INVALID PROOF-OF-WORK* + *CHAIN BROKEN*.
- To hide the change an attacker would have to re-mine that block **and every
  block after it**.

While the ledger is invalid, **new transactions are refused** until the admin
restores the data.

---

## ✨ Features

### Manufacturer
- Register products (name, category, batch, site) → mined block with nonce and hash shown
- Ship products to an approved **Distributor**

### Distributor
- Receive shipments addressed to it
- Ship to an approved **Retailer**

### Retailer
- Receive shipments
- **Sell to consumer** — the final block of the journey

### All participants
- Dashboard with live counters and a live clock
- My Products (filter, search, print)
- Track / Verify any product, Blockchain Explorer
- Change password

### Admin
- Live dashboard: participants, pending approvals, products, blocks, products by status
- **Automatic ledger audit every 30 seconds** (green VALID / red TAMPERED banner)
- Approve / block / unblock participants
- All Products, Blockchain Explorer (tampered blocks shown in red, block details with every check)
- **Tamper Simulator** — attacks the ledger on purpose for the demo, with full restore

### Public (no login)
- **Verify a Product** from the login screen

---

## 📸 Screenshots

| Login | Admin Dashboard |
|---|---|
| ![](screenshots/login.png) | ![](screenshots/admin_dashboard.png) |

| Verified product | Tampered product |
|---|---|
| ![](screenshots/track_authentic.png) | ![](screenshots/track_tampered.png) |

| Blockchain Explorer | Tamper detected on dashboard |
|---|---|
| ![](screenshots/blockchain_explorer.png) | ![](screenshots/admin_tamper_detected.png) |

| Manufacturer Dashboard | Tamper Simulator |
|---|---|
| ![](screenshots/manufacturer_dashboard.png) | ![](screenshots/tamper_simulator.png) |

---

## 🛠 Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| GUI | Java Swing / AWT (header, logo, splash and journey diagram drawn with Java2D) |
| Blockchain | Own implementation: SHA-256 (`MessageDigest`), proof-of-work, chain validation |
| Database | MySQL 8.0 |
| Connectivity | JDBC + MySQL Connector/J |
| IDE / Build | Apache NetBeans + Apache Ant |

---

## 🏗 Architecture

```
┌──────────────────────────────────────────────┐
│ UI layer (ui)                Swing windows    │
└──────────────────────┬───────────────────────┘
                       │
┌──────────────────────▼───────────────────────┐
│ Service layer (service)                      │  BlockchainService: rules, locks,
│                                              │  DB transactions, mining
└──────────┬──────────────────────┬────────────┘
           │                      │
┌──────────▼──────────┐ ┌─────────▼────────────┐
│ Blockchain core     │ │ DAO layer (dao)      │  GenericDAO<T,K>, UserDAO,
│ Block, ParallelMiner│ │ every SQL statement  │  ParticipantDAO, ProductDAO,
│ ChainValidator      │ │ lives here           │  BlockDAO, TamperDAO, ReportDAO
└─────────────────────┘ └─────────┬────────────┘
                                  │ JDBC
                  ┌───────────────▼──────────────┐
                  │ DBConnection (Singleton)      │
                  │ → MySQL supply_chain_db       │
                  └──────────────────────────────┘
```

---

## 📁 Project Structure

```
Blockchain-Supply-Chain-System/
├── supply_chain_schema.sql        database, tables, admin account, MySQL user
├── README.md, screenshots/
├── build.xml, manifest.mf, nbproject/
└── src/
    ├── db.properties              database URL, user, password
    └── blockchain/supplychain/
        ├── Main.java
        ├── model/        Person (abstract), Admin, Product, SupplyChainTransaction (immutable),
        │                 DashboardStats, TamperRecord,
        │                 enums: Role, ParticipantStatus, ProductStatus, TransactionType,
        │                 ProductCategory, TamperField
        ├── participant/  Participant (abstract), Manufacturer, Distributor, Retailer,
        │                 ParticipantFactory
        ├── blockchain/   Hashable (interface), Block, ParallelMiner, MiningResult,
        │                 ChainValidator, ValidationReport
        ├── exception/    SupplyChainException + 8 custom exceptions
        ├── db/           DBConnection (Singleton)
        ├── dao/          GenericDAO<T,K>, UserDAO, ParticipantDAO, ProductDAO,
        │                 BlockDAO, TamperDAO, ReportDAO
        ├── service/      BlockchainService, ProductLockManager, ProductIdGenerator,
        │                 ProductVerification, TransactionWork<T>
        ├── util/         HashUtil (ThreadLocal), PasswordUtil, Validator, BackgroundTask,
        │                 TableModelBuilder, MessageUtil, DateUtil
        └── ui/           BaseFrame (abstract), CustodyActionFrame (abstract) →
                          ShipProductFrame / ReceiveProductFrame / SellProductFrame,
                          ProductListFrame → AllProductsFrame, LoginFrame, RegisterFrame,
                          SplashWindow, AdminDashboard, ParticipantDashboard,
                          RegisterProductFrame, TrackProductFrame, BlockchainExplorerFrame,
                          TamperSimulatorFrame, ManageParticipantsFrame, ChangePasswordFrame,
                          HeaderPanel, Logo, JourneyPanel, ClockLabel, MiningStatusLabel,
                          LedgerCellRenderer, UITheme
```

---

## 🎯 Java Concepts Implemented (Rubric Mapping)

### 1. OOP — Polymorphism, Inheritance, Exception Handling, Interfaces (10)

| Concept | Where | What it shows |
|---|---|---|
| **Inheritance** | `Person` → `Admin`, `Participant` → `Manufacturer` / `Distributor` / `Retailer` | 3-level hierarchy |
| | `BaseFrame` → every screen | shared window setup |
| | `CustodyActionFrame` → `ShipProductFrame`, `ReceiveProductFrame`, `SellProductFrame` | **template method** pattern |
| | `ProductListFrame` → `AllProductsFrame` | reuse by overriding only `fetch()` |
| | `SupplyChainException` → 8 child exceptions | exception hierarchy |
| **Abstraction** | `Person`, `Participant`, `BaseFrame`, `CustodyActionFrame` | abstract methods `getRole()`, `getAllowedReceiverRole()`, `getHeldStatus()`, `perform()` |
| **Runtime polymorphism** | `Participant` methods `canCreateProducts()`, `canShip()`, `canReceive()`, `canSellToConsumer()` | the service and the dashboard never check the role with `if`; each object answers for itself |
| | `UserDAO.authenticate()` returns `Person` | Admin or participant dashboard; `getWelcomeMessage()` differs |
| | `ChangePasswordFrame(Person)` | one screen for every user type |
| | `LedgerCellRenderer`, `HeaderPanel.paintComponent()`, `JourneyPanel` | overriding Swing methods |
| **Interfaces** | `Hashable` with a **default** method `isHashValid()` | implemented by `Block` |
| | `GenericDAO<T,K>` with **default** `count()` and `update()` | `BlockDAO` keeps the default `update()` that refuses edits — blocks are append-only |
| | `TransactionWork<T>` (`@FunctionalInterface`) | lambdas passed to `inTransaction()` |
| | `Runnable`, `ActionListener`, `Callable` | thread and Swing interfaces |
| **Exception handling** | `exception/` | `ChainTamperedException` (stores first bad block), `UnauthorizedActionException`, `InvalidStateTransitionException`, `ProductNotFoundException`, `MiningException`, `AuthenticationException`, `InvalidInputException`, `DatabaseException` |
| | DAOs and services | try-with-resources, try-catch-finally, rollback in `catch`, multi-catch, re-throw, `throws` |
| **Encapsulation / immutability** | `SupplyChainTransaction`, `Block`, `MiningResult` | final fields, no setters |
| **Factory** | `ParticipantFactory` | returns the parent type |
| **Enums** | `Role`, `ProductStatus`, `TransactionType`, `TamperField` … | enums with fields, constructors and methods |

### 2. Collections & Generics (6)

| Concept | Where |
|---|---|
| `List` / `ArrayList` | the chain, every `findAll()` |
| `Set` / `HashSet` | unique product IDs (`ProductIdGenerator`), invalid block numbers |
| `TreeMap` | `ValidationReport` — problems sorted, `firstKey()` = first broken block |
| `EnumMap<ProductStatus,Integer>` | dashboard counts (`ReportDAO`) |
| `ConcurrentHashMap` | per-product locks (`ProductLockManager`) |
| `Collections.synchronizedSet` | reserved product IDs (`BlockchainService`) |
| `Optional<T>` | every `findById()` |
| Unmodifiable views | `ValidationReport.getProblems()`, `ProductVerification.getHistory()` |
| Streams | filtering in product lists, explorer, participant list |
| **Generic interface** | `GenericDAO<T, K>` → `ProductDAO<Product,String>`, `BlockDAO<Block,Integer>`, `ParticipantDAO<Participant,Integer>` |
| **Generic methods** | `BlockchainService.<T>inTransaction()`, `TableModelBuilder.<T>build()`, `BackgroundTask.<T>run()`, `BaseFrame.<T>place()` |
| Generic Swing | `JComboBox<Role>`, `JComboBox<Product>`, `JComboBox<Participant>`, `SwingWorker<T,Void>` |

### 3. Multithreading & Synchronization (4)

| Concept | Where |
|---|---|
| **Parallel mining** — `ExecutorService` + `Callable` + `invokeAll` | `ParallelMiner` (each thread tries different nonces) |
| `AtomicBoolean`, `AtomicReference`, `LongAdder` | `ParallelMiner` (stop flag, single winner, attempt counter) |
| **Parallel validation** — `ExecutorService` + `Future` | `ChainValidator` (chain split into chunks) |
| `ScheduledExecutorService` | `AdminDashboard` — ledger auditor every 30 s |
| `ThreadLocal<MessageDigest>` | `HashUtil` — each thread gets its own SHA-256 object |
| `Thread` + `Runnable` | `SplashWindow` (does real startup work), `ClockLabel` (daemon) |
| `volatile` | `ClockLabel.running`, `SplashWindow.startupError` |
| `SwingWorker` | `BackgroundTask` — every DB call and mining run off the UI thread |
| `javax.swing.Timer` | `MiningStatusLabel` shows live hash count |
| `synchronized` method | `DBConnection.getInstance()` |
| `static synchronized` method | `ProductIdGenerator.next()` |
| `synchronized` blocks — per-product lock + chain lock, **always in the same order** | `BlockchainService` (no fork, no deadlock) |
| DB row locks | `SELECT … FOR UPDATE` on `chain_state` and `products` |

**Tested:** 10 threads shipping the same product at once → exactly 1 succeeds;
20 threads registering products at once → 20 unique IDs and a valid, gap-free chain.

### 4. Classes for Database Operations (7)
- `db/DBConnection` — Singleton, settings from `db.properties`
- `dao/GenericDAO<T,K>` — common contract with default methods
- `UserDAO` (login, register, password), `ParticipantDAO`, `ProductDAO`, `BlockDAO` (ledger + chain tip), `TamperDAO` (demo + restore), `ReportDAO` (COUNT / GROUP BY)
- `service/BlockchainService` — multi-table operations in one transaction

### 5 & 6. JDBC — Connectivity and Implementation (3 + 3)
- `DriverManager.getConnection()` with settings from `db.properties`
- `PreparedStatement` everywhere (SQL-injection safe); column names in the tamper demo come only from the `TamperField` whitelist
- `executeQuery` / `executeUpdate` / `ResultSet`, `RETURN_GENERATED_KEYS`
- **Transactions**: `setAutoCommit(false)`, `commit()`, `rollback()` — product update + new block saved together
- `SELECT … FOR UPDATE`, 3-way `JOIN`, `LEFT JOIN`, `COUNT`, `GROUP BY`, sub-queries
- try-with-resources closes every `Connection`, `PreparedStatement` and `ResultSet`

---

## 💻 Requirements

| Software | Version |
|---|---|
| JDK | 17+ |
| Apache NetBeans | latest |
| MySQL Server + Workbench | 8.0 |
| MySQL Connector/J | 8.0+ (Platform Independent JAR) |

---

## ⚙️ Setup Guide

### Step 1 — Create the database
1. Open **MySQL Workbench** → connect to **Local instance MySQL80** (as root).
2. **File → Open SQL Script** → `supply_chain_schema.sql` → click **⚡ Execute**.
3. Refresh **Schemas** → `supply_chain_db` with 5 tables:
   `users`, `products`, `blocks`, `chain_state`, `tamper_log`.

The script also creates the default admin and the MySQL user `scmuser` / `scm123`.

### Step 2 — Check `src/db.properties`
```properties
db.url=jdbc:mysql://localhost:3306/supply_chain_db?useSSL=false&allowPublicKeyRetrieval=true
db.user=scmuser
db.password=scm123
```

### Step 3 — Open in NetBeans
1. Extract the project, e.g. to `E:\Projects\Blockchain-Supply-Chain-System`.
2. **File → Open Project** → select the folder.
3. The connector is expected at `D:\libs\mysql-connector-j-26.7.0.jar`.
   If yours is elsewhere: right-click project → **Properties → Libraries** → remove the
   broken entry → **+ → Add JAR/Folder**.
4. Main class is already set to `blockchain.supplychain.Main`.

---

## ▶️ How to Run
1. Make sure the **MySQL80** service is running.
2. Right-click the project → **Clean and Build** → `BUILD SUCCESSFUL`.
3. **F6** or **▶ Run**.
4. The splash screen mines the **genesis block** on the first run, then the login opens.

---

## 🔑 Default Login

| Role | Username | Password |
|---|---|---|
| Admin | `admin` | `admin123` (choose **Login As: Admin**) |

Participants register themselves with **Register as Participant** and can log in after the admin approves them.

---

## 🎬 Demo Flow

1. **Register as Participant** three times: one Manufacturer, one Distributor, one Retailer.
2. Login as **Admin** → **Manage Participants** → **Approve** all three.
3. Login as **Manufacturer** → **Register Product** (watch the live mining counter) → note the Product ID.
4. **Ship Product** → choose the Distributor.
5. Login as **Distributor** → **Receive Shipment** → **Ship Product** → choose the Retailer.
6. Login as **Retailer** → **Receive Shipment** → **Sell to Consumer**.
7. On the login screen click **Verify a Product** → enter the Product ID → **AUTHENTIC** with the full journey.
8. Login as **Admin** → **Tamper Simulator** → change a block of that product.
9. **Blockchain Explorer** → the block turns **red**; the dashboard banner turns **red**; Verify shows **TAMPERED**; any new transaction is refused.
10. **Tamper Simulator → Restore Everything** → the chain is valid again.

---

## 📐 Supply-Chain Rules

| Rule | Enforced by |
|---|---|
| Only a Manufacturer can register products | `Participant.canCreateProducts()` |
| Manufacturer ships only to a Distributor; Distributor only to a Retailer | `getAllowedReceiverRole()` |
| Retailers do not ship, they sell to consumers | `canShip()` / `canSellToConsumer()` |
| Only the current holder can ship or sell a product | `BlockchainService` |
| Only the addressed receiver can confirm receipt | `BlockchainService` |
| A product in transit or already sold cannot be shipped again | `InvalidStateTransitionException` |
| Pending or blocked participants cannot log in or transact | `UserDAO`, `requireActive()` |
| No new block while the ledger is tampered | `ChainTamperedException` |

---

## 🗄 Database Schema

| Table | Purpose / key columns |
|---|---|
| `users` | user_id (PK), username (unique), password_hash, salt, role, full_name, company, location, email, phone, status |
| `products` | product_id (PK), name, category, batch_no, manufacturer_id (FK), current_owner_id (FK), pending_receiver_id (FK), status — the **current** state |
| `blocks` | block_index (PK), timestamp_ms, previous_hash, hash, nonce, difficulty, product_id (FK), txn_type, from/to, location, remarks — the **history** |
| `chain_state` | one row: last_index, last_hash — locked while a block is added |
| `tamper_log` | demo changes with original value and hash, for restore |

---

## 🩺 Troubleshooting

| Pop-up message | Fix |
|---|---|
| *Could not connect … Access denied* | Run the full schema script (it creates `scmuser`) or fix `db.properties`, then **Clean and Build** |
| *Could not connect … Communications link failure* | Start the **MySQL80** service |
| *No suitable driver* | Add the Connector/J JAR in **Properties → Libraries** |
| *Unknown database 'supply_chain_db'* | Run `supply_chain_schema.sql` |
| *Invalid username, password or role* | Check the **Login As** dropdown (admin → **Admin**) |
| *Your registration is waiting for admin approval* | Login as admin → Manage Participants → Approve |
| *Blockchain integrity check FAILED* | Admin → Tamper Simulator → **Restore Everything** |
| *No products are available for this action* | e.g. nothing has been shipped to you yet |

---

## ⚠️ Known Limitations
- Single-node blockchain stored in one MySQL database (no peer-to-peer network or consensus between nodes).
- Proof-of-work difficulty is kept low (4) so mining takes well under a second on a laptop.
- No digital signatures per participant; identity comes from the login.
- The Tamper Simulator is for demonstration and should be removed in a real deployment.

---

## 📄 License
For educational and academic use.
