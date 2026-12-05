package com.example.totp.model;

public class User {
    private Long id;
    private String username;
    private String totpSecret;
    private boolean totpEnabled;

    public User() {
    }

    public User(Long id, String username, String totpSecret, boolean totpEnabled) {
        this.id = id;
        this.username = username;
        this.totpSecret = totpSecret;
        this.totpEnabled = totpEnabled;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getTotpSecret() {
        return totpSecret;
    }

    public void setTotpSecret(String totpSecret) {
        this.totpSecret = totpSecret;
    }

    public boolean isTotpEnabled() {
        return totpEnabled;
    }

    public void setTotpEnabled(boolean totpEnabled) {
        this.totpEnabled = totpEnabled;
    }
}