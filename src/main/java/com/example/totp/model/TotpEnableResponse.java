package com.example.totp.model;

public class TotpEnableResponse {
    private String secret;
    private String qrCodeDataUri;
    private String otpAuthUrl;

    public TotpEnableResponse() {
    }

    public TotpEnableResponse(String secret, String qrCodeDataUri, String otpAuthUrl) {
        this.secret = secret;
        this.qrCodeDataUri = qrCodeDataUri;
        this.otpAuthUrl = otpAuthUrl;
    }

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public String getQrCodeDataUri() {
        return qrCodeDataUri;
    }

    public void setQrCodeDataUri(String qrCodeDataUri) {
        this.qrCodeDataUri = qrCodeDataUri;
    }

    public String getOtpAuthUrl() {
        return otpAuthUrl;
    }

    public void setOtpAuthUrl(String otpAuthUrl) {
        this.otpAuthUrl = otpAuthUrl;
    }
}