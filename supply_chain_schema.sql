-- =====================================================================
-- Blockchain Supply Chain Management System - database setup
-- Open this file in MySQL Workbench (File > Open SQL Script) as root
-- and click the lightning Execute button once.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS supply_chain_db CHARACTER SET utf8mb4;
USE supply_chain_db;

-- Admin + all supply-chain participants (Manufacturer, Distributor, Retailer).
-- Passwords are stored as SHA-256(salt + password), never as plain text.
CREATE TABLE IF NOT EXISTS users (
    user_id        INT AUTO_INCREMENT PRIMARY KEY,
    username       VARCHAR(20)  NOT NULL UNIQUE,
    password_hash  CHAR(64)     NOT NULL,
    salt           CHAR(32)     NOT NULL,
    role           ENUM('ADMIN', 'MANUFACTURER', 'DISTRIBUTOR', 'RETAILER') NOT NULL,
    full_name      VARCHAR(60)  NOT NULL,
    company        VARCHAR(80)  NOT NULL,
    location       VARCHAR(80)  NOT NULL,
    email          VARCHAR(80),
    phone          CHAR(10),
    status         ENUM('PENDING', 'ACTIVE', 'BLOCKED') NOT NULL DEFAULT 'PENDING',
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE = InnoDB;

-- CURRENT state of every product (who holds it right now).
CREATE TABLE IF NOT EXISTS products (
    product_id           VARCHAR(16)  PRIMARY KEY,
    name                 VARCHAR(80)  NOT NULL,
    category             ENUM('ELECTRONICS', 'PHARMACEUTICALS', 'FOOD', 'APPAREL', 'AUTOMOTIVE', 'AGRICULTURE', 'OTHER') NOT NULL,
    batch_no             VARCHAR(30)  NOT NULL,
    manufacturer_id      INT          NOT NULL,
    current_owner_id     INT          NOT NULL,
    pending_receiver_id  INT          NULL,
    status               ENUM('AT_MANUFACTURER', 'IN_TRANSIT', 'AT_DISTRIBUTOR', 'AT_RETAILER', 'SOLD') NOT NULL,
    created_at           TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_prod_manufacturer FOREIGN KEY (manufacturer_id)     REFERENCES users(user_id),
    CONSTRAINT fk_prod_owner        FOREIGN KEY (current_owner_id)    REFERENCES users(user_id),
    CONSTRAINT fk_prod_receiver     FOREIGN KEY (pending_receiver_id) REFERENCES users(user_id),
    INDEX idx_prod_owner (current_owner_id),
    INDEX idx_prod_receiver (pending_receiver_id)
) ENGINE = InnoDB;

-- THE BLOCKCHAIN: complete, append-only HISTORY. Each row is one mined block.
CREATE TABLE IF NOT EXISTS blocks (
    block_index    INT          PRIMARY KEY,
    timestamp_ms   BIGINT       NOT NULL,
    previous_hash  VARCHAR(64)  NOT NULL,
    hash           CHAR(64)     NOT NULL,
    nonce          BIGINT       NOT NULL,
    difficulty     INT          NOT NULL,
    product_id     VARCHAR(16)  NULL,
    txn_type       ENUM('GENESIS', 'CREATED', 'SHIPPED', 'RECEIVED', 'SOLD') NOT NULL,
    from_id        INT          NULL,
    from_party     VARCHAR(80),
    to_id          INT          NULL,
    to_party       VARCHAR(100),
    location       VARCHAR(100),
    remarks        VARCHAR(200),
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_block_product FOREIGN KEY (product_id) REFERENCES products(product_id),
    INDEX idx_block_product (product_id)
) ENGINE = InnoDB;

-- Single row pointing at the last block. Locked with FOR UPDATE while a block
-- is added, so two blocks can never get the same index.
CREATE TABLE IF NOT EXISTS chain_state (
    id          INT PRIMARY KEY,
    last_index  INT         NOT NULL,
    last_hash   VARCHAR(64) NOT NULL
) ENGINE = InnoDB;

INSERT IGNORE INTO chain_state (id, last_index, last_hash) VALUES (1, -1, '0');

-- Log for the Tamper Simulator demo (lets the admin restore the original data).
CREATE TABLE IF NOT EXISTS tamper_log (
    id                 INT AUTO_INCREMENT PRIMARY KEY,
    block_index        INT          NOT NULL,
    field_name         VARCHAR(20)  NOT NULL,
    original_value     VARCHAR(200),
    new_value          VARCHAR(200),
    original_hash      CHAR(64)     NOT NULL,
    hash_recalculated  BOOLEAN      NOT NULL DEFAULT FALSE,
    tampered_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    restored           BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_tamper_block FOREIGN KEY (block_index) REFERENCES blocks(block_index)
) ENGINE = InnoDB;

-- Default admin ->  username: admin   password: admin123
INSERT IGNORE INTO users (username, password_hash, salt, role, full_name, company, location, status)
VALUES ('admin', '845120b8593efdc647dcab8bb6b74e2668a8504b5f4de28291008d984edf7022', '7a2c9e4b1d6f3a8c5e0b2d4f6a8c1e3b', 'ADMIN', 'Network Administrator', 'ChainTrack Network', 'Head Office', 'ACTIVE');

-- MySQL user that the application connects with (see src/db.properties)
CREATE USER IF NOT EXISTS 'scmuser'@'localhost' IDENTIFIED BY 'scm123';
GRANT SELECT, INSERT, UPDATE, DELETE ON supply_chain_db.* TO 'scmuser'@'localhost';
FLUSH PRIVILEGES;
