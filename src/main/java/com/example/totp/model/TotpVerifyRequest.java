package com.example.totp.model;

public class TotpVerifyRequest {
    private Long userId;
    private String code;

    public TotpVerifyRequest() {
    }

    public TotpVerifyRequest(Long userId, String code) {
        this.userId = userId;
        this.code = code;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }
}