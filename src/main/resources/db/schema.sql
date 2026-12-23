-- Bank Management System schema (MySQL 8+, also runs on H2 in MySQL mode for tests).
-- Usage:
--   mysql -u <user> -p -e "CREATE DATABASE IF NOT EXISTS bms CHARACTER SET utf8mb4"
--   mysql -u <user> -p bms < src/main/resources/db/schema.sql

-- Page 1 of the application form: personal details
CREATE TABLE IF NOT EXISTS signup (
    formno      VARCHAR(10)  NOT NULL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    father_name VARCHAR(100) NOT NULL,
    dob         DATE         NOT NULL,
    gender      VARCHAR(10)  NOT NULL,
    email       VARCHAR(120) NOT NULL,
    marital     VARCHAR(20)  NOT NULL,
    address     VARCHAR(255) NOT NULL,
    city        VARCHAR(60)  NOT NULL,
    pincode     VARCHAR(10)  NOT NULL,
    state       VARCHAR(60)  NOT NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Page 2: additional details
CREATE TABLE IF NOT EXISTS signup2 (
    formno     VARCHAR(10) NOT NULL PRIMARY KEY,
    religion   VARCHAR(30),
    category   VARCHAR(30),
    income     VARCHAR(30),
    education  VARCHAR(30),
    occupation VARCHAR(30),
    pan        VARCHAR(10),
    aadhar     VARCHAR(12) NOT NULL,
    scitizen   VARCHAR(3),
    eaccount   VARCHAR(3),
    CONSTRAINT fk_signup2_form FOREIGN KEY (formno) REFERENCES signup (formno)
);

-- Page 3: account details (the PIN is NOT stored here)
CREATE TABLE IF NOT EXISTS signup3 (
    formno   VARCHAR(10)  NOT NULL PRIMARY KEY,
    atype    VARCHAR(40)  NOT NULL,
    cardno   CHAR(16)     NOT NULL UNIQUE,
    facility VARCHAR(255),
    CONSTRAINT fk_signup3_form FOREIGN KEY (formno) REFERENCES signup (formno)
);

-- Card credentials: salted PBKDF2 hash of the PIN plus a failed-attempt counter
CREATE TABLE IF NOT EXISTS login (
    cardno          CHAR(16)     NOT NULL PRIMARY KEY,
    pin_hash        VARCHAR(255) NOT NULL,
    failed_attempts INT          NOT NULL DEFAULT 0,
    locked          BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_login_card FOREIGN KEY (cardno) REFERENCES signup3 (cardno)
);

-- Ledger: one row per deposit or withdrawal, keyed by card number (not by PIN)
CREATE TABLE IF NOT EXISTS bank (
    id       BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    cardno   CHAR(16)    NOT NULL,
    txn_date TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    mode     VARCHAR(12) NOT NULL,
    amount   BIGINT      NOT NULL,
    CONSTRAINT fk_bank_card FOREIGN KEY (cardno) REFERENCES login (cardno),
    CONSTRAINT chk_bank_mode CHECK (mode IN ('Deposit', 'Withdrawal')),
    CONSTRAINT chk_bank_amount CHECK (amount > 0),
    INDEX idx_bank_card_date (cardno, txn_date)
);
