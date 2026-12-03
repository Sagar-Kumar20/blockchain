USE supply_chain_db;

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
