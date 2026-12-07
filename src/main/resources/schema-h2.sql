CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(255) NOT NULL UNIQUE,
    totp_secret VARCHAR(255),
    totp_enabled BOOLEAN NOT NULL DEFAULT FALSE
);

-- Seed users for demo
MERGE INTO users (username) KEY (username) VALUES ('Alice');
MERGE INTO users (username) KEY (username) VALUES ('Bob');
MERGE INTO users (username) KEY (username) VALUES ('Charlie');