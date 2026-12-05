package com.example.totp.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.apache.commons.codec.binary.Base32;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;

/**
 * TOTP implementation based on RFC 6238.
 * Uses HMAC-SHA1 with 30-second time step and 6-digit codes.
 */
@Service
public class TotpService {

    private static final int TIME_STEP_SECONDS = 30;
    private static final int CODE_DIGITS = 6;
    private static final int SECRET_SIZE_BYTES = 20; // 160 bits as recommended by RFC 4226
    private static final String HMAC_ALGORITHM = "HmacSHA1";
    private static final String ISSUER = "TOTP-Demo";

    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * Generates a new random Base32-encoded secret key.
     */
    public String generateSecret() {
        byte[] buffer = new byte[SECRET_SIZE_BYTES];
        secureRandom.nextBytes(buffer);
        Base32 base32 = new Base32();
        return base32.encodeToString(buffer);
    }

    /**
     * Generates a TOTP code for the given secret at the current time.
     */
    public String generateCode(String secretBase32) {
        return generateCode(secretBase32, Instant.now().getEpochSecond());
    }

    /**
     * Generates a TOTP code for the given secret at the specified time.
     */
    public String generateCode(String secretBase32, long timeSeconds) {
        long counter = timeSeconds / TIME_STEP_SECONDS;
        byte[] counterBytes = new byte[8];
        for (int i = 7; i >= 0; i--) {
            counterBytes[i] = (byte) (counter & 0xff);
            counter >>= 8;
        }

        try {
            Base32 base32 = new Base32();
            byte[] keyBytes = base32.decode(secretBase32);

            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            SecretKeySpec keySpec = new SecretKeySpec(keyBytes, HMAC_ALGORITHM);
            mac.init(keySpec);
            byte[] hash = mac.doFinal(counterBytes);

            // Dynamic truncation (RFC 4226 Section 5.3)
            int offset = hash[hash.length - 1] & 0x0f;
            int b0 = (hash[offset] & 0x7f) << 24;
            int b1 = (hash[offset + 1] & 0xff) << 16;
            int b2 = (hash[offset + 2] & 0xff) << 8;
            int b3 = hash[offset + 3] & 0xff;
            int binaryCode = b0 | b1 | b2 | b3;

            int otp = binaryCode % (int) Math.pow(10, CODE_DIGITS);
            return String.format("%0" + CODE_DIGITS + "d", otp);
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate TOTP code", e);
        }
    }

    /**
     * Verifies a TOTP code against the secret.
     * Accepts codes from the current time step and adjacent steps
     * (one before and one after) to account for clock skew.
     */
    public boolean verifyCode(String secretBase32, String code) {
        long now = Instant.now().getEpochSecond();
        // Check current, previous, and next time step (allows ~30s clock skew)
        for (int offset = -1; offset <= 1; offset++) {
            long timeStep = now + (offset * TIME_STEP_SECONDS);
            if (generateCode(secretBase32, timeStep).equals(code)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Generates a QR code PNG as a Base64 data URI string.
     */
    public String generateQrCodeDataUri(String secretBase32, String username) {
        String otpAuthUrl = String.format(
                "otpauth://totp/%s:%s?secret=%s&issuer=%s&algorithm=SHA1&digits=%d&period=%d",
                ISSUER, username, secretBase32, ISSUER, CODE_DIGITS, TIME_STEP_SECONDS
        );

        try {
            QRCodeWriter qrCodeWriter = new QRCodeWriter();
            BitMatrix bitMatrix = qrCodeWriter.encode(otpAuthUrl, BarcodeFormat.QR_CODE, 300, 300);
            ByteArrayOutputStream pngOutputStream = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(bitMatrix, "PNG", pngOutputStream);
            byte[] pngData = pngOutputStream.toByteArray();
            String base64Image = Base64.getEncoder().encodeToString(pngData);
            return "data:image/png;base64," + base64Image;
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate QR code", e);
        }
    }

    /**
     * Returns the otpauth URL for manual entry.
     */
    public String getOtpAuthUrl(String secretBase32, String username) {
        return String.format(
                "otpauth://totp/%s:%s?secret=%s&issuer=%s&algorithm=SHA1&digits=%d&period=%d",
                ISSUER, username, secretBase32, ISSUER, CODE_DIGITS, TIME_STEP_SECONDS
        );
    }
}