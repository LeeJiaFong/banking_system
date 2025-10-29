CREATE DATABASE IF NOT EXISTS bank_db;
USE bank_db;

CREATE TABLE accounts (
account_number BIGINT PRIMARY KEY,
pin VARCHAR(255) NOT NULL,
account_holder VARCHAR(100) NOT NULL,
balance DECIMAL(15, 2) NOT NULL DEFAULT 0.00
);

CREATE TABLE transactions (
transaction_id INT AUTO_INCREMENT PRIMARY KEY,
timestamp DATETIME DEFAULT CURRENT_TIMESTAMP,
account_number_source BIGINT NOT NULL,
account_number_destination BIGINT,
type ENUM('DEPOSIT', 'WITHDRAW', 'TRANSFER') NOT NULL,
status ENUM('SUCCESS', 'FAILED') NOT NULL,
amount DECIMAL(15, 2) NOT NULL,
FOREIGN KEY (account_number_source) REFERENCES accounts(account_number)
);