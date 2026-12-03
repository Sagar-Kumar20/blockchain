CREATE DATABASE IF NOT EXISTS supply_chain_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE supply_chain_db;

CREATE TABLE IF NOT EXISTS users (
    user_id               INT AUTO_INCREMENT PRIMARY KEY,
    username              VARCHAR(20)  NOT NULL UNIQUE,
    password_hash         VARCHAR(128) NOT NULL,
    salt                  CHAR(32)     NOT NULL,
    role                  ENUM('ADMIN', 'MANUFACTURER', 'DISTRIBUTOR', 'RETAILER') NOT NULL,
    full_name             VARCHAR(60)  NOT NULL,
    company               VARCHAR(80)  NOT NULL,
    location              VARCHAR(80)  NOT NULL,
    email                 VARCHAR(80),
    phone                 CHAR(10),
    status                ENUM('PENDING', 'ACTIVE', 'BLOCKED') NOT NULL DEFAULT 'PENDING',
    public_key            VARCHAR(256) NULL,
    encrypted_private_key TEXT         NULL,
    key_iv                VARCHAR(32)  NULL,
    created_at            TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_users_username_role (username, role),
    INDEX idx_users_role_status (role, status),
    INDEX idx_users_created_at (created_at)
) ENGINE = InnoDB;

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
    INDEX idx_prod_manufacturer (manufacturer_id),
    INDEX idx_prod_owner_created (current_owner_id, created_at),
    INDEX idx_prod_receiver_status (pending_receiver_id, status, product_id),
    INDEX idx_prod_status (status),
    INDEX idx_prod_created_at (created_at)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS blocks (
    block_index       INT          PRIMARY KEY,
    timestamp_ms      BIGINT       NOT NULL,
    previous_hash     VARCHAR(64)  NOT NULL,
    hash              CHAR(64)     NOT NULL,
    nonce             BIGINT       NOT NULL,
    difficulty        INT          NOT NULL,
    product_id        VARCHAR(16)  NULL,
    txn_type          ENUM('GENESIS', 'CREATED', 'SHIPPED', 'RECEIVED', 'SOLD') NOT NULL,
    from_id           INT          NULL,
    from_party        VARCHAR(80),
    to_id             INT          NULL,
    to_party          VARCHAR(100),
    location          VARCHAR(100),
    remarks           VARCHAR(200),
    signer_public_key VARCHAR(256) NULL,
    signature         VARCHAR(256) NULL,
    created_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_block_product FOREIGN KEY (product_id) REFERENCES products(product_id),
    UNIQUE INDEX uq_block_hash (hash),
    INDEX idx_block_product_index (product_id, block_index),
    INDEX idx_block_txn_type (txn_type),
    INDEX idx_block_timestamp (timestamp_ms),
    INDEX idx_block_from_to (from_id, to_id)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS chain_state (
    id          INT PRIMARY KEY,
    last_index  INT         NOT NULL,
    last_hash   VARCHAR(64) NOT NULL
) ENGINE = InnoDB;

INSERT IGNORE INTO chain_state (id, last_index, last_hash) VALUES (1, -1, '0');
