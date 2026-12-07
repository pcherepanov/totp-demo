package com.example.totp.repository;

import com.example.totp.model.User;
import jakarta.annotation.PostConstruct;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class UserRepository {

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<User> rowMapper = (rs, rowNum) -> new User(
            rs.getLong("id"),
            rs.getString("username"),
            rs.getString("totp_secret"),
            rs.getInt("totp_enabled") == 1
    );

    public UserRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @PostConstruct
    public void init() {
        String url;
        try (var conn = jdbcTemplate.getDataSource().getConnection()) {
            url = conn.getMetaData().getURL();
        } catch (Exception e) {
            throw new RuntimeException("Failed to detect database", e);
        }

        if (url.contains("h2")) {
            jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS users ("
                    + "id BIGINT AUTO_INCREMENT PRIMARY KEY, "
                    + "username VARCHAR(255) NOT NULL UNIQUE, "
                    + "totp_secret VARCHAR(255), "
                    + "totp_enabled BOOLEAN NOT NULL DEFAULT FALSE"
                    + ")");
            jdbcTemplate.update("MERGE INTO users (username) KEY (username) VALUES ('Alice')");
            jdbcTemplate.update("MERGE INTO users (username) KEY (username) VALUES ('Bob')");
            jdbcTemplate.update("MERGE INTO users (username) KEY (username) VALUES ('Charlie')");
        } else {
            jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS users ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "username TEXT NOT NULL UNIQUE, "
                    + "totp_secret TEXT, "
                    + "totp_enabled INTEGER NOT NULL DEFAULT 0"
                    + ")");
            jdbcTemplate.update("INSERT OR IGNORE INTO users (username) VALUES ('Alice')");
            jdbcTemplate.update("INSERT OR IGNORE INTO users (username) VALUES ('Bob')");
            jdbcTemplate.update("INSERT OR IGNORE INTO users (username) VALUES ('Charlie')");
        }
    }

    public List<User> findAll() {
        return jdbcTemplate.query("SELECT id, username, totp_secret, totp_enabled FROM users ORDER BY username", rowMapper);
    }

    public Optional<User> findById(Long id) {
        List<User> users = jdbcTemplate.query(
                "SELECT id, username, totp_secret, totp_enabled FROM users WHERE id = ?",
                rowMapper, id
        );
        return users.isEmpty() ? Optional.empty() : Optional.of(users.get(0));
    }

    public Optional<User> findByUsername(String username) {
        List<User> users = jdbcTemplate.query(
                "SELECT id, username, totp_secret, totp_enabled FROM users WHERE username = ?",
                rowMapper, username
        );
        return users.isEmpty() ? Optional.empty() : Optional.of(users.get(0));
    }

    public void enableTotp(Long userId, String secret) {
        jdbcTemplate.update(
                "UPDATE users SET totp_secret = ?, totp_enabled = 1 WHERE id = ?",
                secret, userId
        );
    }

    public void disableTotp(Long userId) {
        jdbcTemplate.update(
                "UPDATE users SET totp_secret = NULL, totp_enabled = 0 WHERE id = ?",
                userId
        );
    }
}