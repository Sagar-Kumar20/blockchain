# ChainTrack Deployment & Setup Guide

## Prerequisites
- JDK 17+
- Apache Maven 3.9+
- MySQL 8.0+

## 1. Configure Environment Variables
Copy `.env.example` to `.env` (never commit `.env` or `config/db.properties`) and export:
- `CHAINTRACK_DB_URL`
- `CHAINTRACK_DB_USER`
- `CHAINTRACK_DB_PASSWORD`
- `CHAINTRACK_KEY_SECRET` (minimum 16 characters; wraps participant ECDSA private keys with AES-256-GCM)
- `CHAINTRACK_ADMIN_USER` & `CHAINTRACK_ADMIN_PASSWORD` (for initial bootstrap)

## 2. Initialize Database
```powershell
.\scripts\init_db.ps1
```

## 3. Build, Test & Verify (Production)
```powershell
mvn clean verify
```
Production builds automatically exclude `dev-src/` (Tamper Simulator).

## 4. Run Application
```powershell
mvn exec:java "-Dexec.mainClass=blockchain.supplychain.Main"
```

## 5. Run Full-Chain Validation Benchmark
```powershell
java -cp target\classes blockchain.supplychain.benchmark.ChainValidationBenchmark
```

## Measured Full-Chain Validation Benchmark (SHA-256 + PoW + ECDSA)
| Blocks | 1-Thread (ms) | N-Thread (ms) | Speedup | Throughput (blocks/sec) |
|---:|---:|---:|---:|---:|
| 10 | 15.32 | 8.18 | 1.87x | 1222.2 |
| 50 | 61.17 | 20.78 | 2.94x | 2405.9 |
| 100 | 101.24 | 32.38 | 3.13x | 3088.5 |
| 250 | 236.20 | 92.75 | 2.55x | 2695.4 |
| 500 | 493.52 | 207.01 | 2.38x | 2415.4 |
