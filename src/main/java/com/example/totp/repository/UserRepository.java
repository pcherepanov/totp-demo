package com.example.totp.repository;

import com.example.totp.model.User;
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