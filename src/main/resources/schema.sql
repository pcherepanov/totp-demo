CREATE TABLE IF NOT EXISTS users (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    username TEXT NOT NULL UNIQUE,
    totp_secret TEXT,
    totp_enabled INTEGER NOT NULL DEFAULT 0
);

-- Seed users for demo
INSERT OR IGNORE INTO users (username) VALUES ('Alice');
INSERT OR IGNORE INTO users (username) VALUES ('Bob');
INSERT OR IGNORE INTO users (username) VALUES ('Charlie');