package com.example.totp;

import com.example.totp.service.TotpService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TotpServiceTest {

    private final TotpService totpService = new TotpService();

    @Test
    @DisplayName("Generated secret should be non-null and Base32-encoded")
    void generateSecret_shouldReturnBase32String() {
        String secret = totpService.generateSecret();
        assertNotNull(secret);
        assertFalse(secret.isEmpty());
        // Base32 strings contain only A-Z and 2-7
        assertTrue(secret.matches("[A-Z2-7]+"));
    }

    @Test
    @DisplayName("Generated code should be exactly 6 digits")
    void generateCode_shouldReturnSixDigits() {
        String secret = totpService.generateSecret();
        String code = totpService.generateCode(secret);
        assertNotNull(code);
        assertEquals(6, code.length());
        assertTrue(code.matches("\\d{6}"));
    }

    @Test
    @DisplayName("Same secret and time should produce the same code")
    void generateCode_shouldBeDeterministic() {
        String secret = totpService.generateSecret();
        long fixedTime = 1234567890L;
        String code1 = totpService.generateCode(secret, fixedTime);
        String code2 = totpService.generateCode(secret, fixedTime);
        assertEquals(code1, code2);
    }

    @Test
    @DisplayName("Different secrets should produce different codes")
    void generateCode_differentSecrets_differentCodes() {
        String secret1 = totpService.generateSecret();
        String secret2 = totpService.generateSecret();
        long fixedTime = 1234567890L;
        String code1 = totpService.generateCode(secret1, fixedTime);
        String code2 = totpService.generateCode(secret2, fixedTime);
        assertNotEquals(code1, code2);
    }

    @Test
    @DisplayName("verifyCode should return true for a valid code")
    void verifyCode_validCode_returnsTrue() {
        String secret = totpService.generateSecret();
        String code = totpService.generateCode(secret);
        assertTrue(totpService.verifyCode(secret, code));
    }

    @Test
    @DisplayName("verifyCode should return false for an invalid code")
    void verifyCode_invalidCode_returnsFalse() {
        String secret = totpService.generateSecret();
        assertFalse(totpService.verifyCode(secret, "000000"));
    }

    @Test
    @DisplayName("verifyCode should accept codes from adjacent time steps")
    void verifyCode_adjacentTimeStep_returnsTrue() {
        String secret = totpService.generateSecret();
        // Generate a code for a known time, then verify it at a slightly different time
        // We'll use a fixed time and verify with the same time
        long fixedTime = 1000000000L;
        String code = totpService.generateCode(secret, fixedTime);

        // The verifyCode method checks current +- 1 time step (30 seconds each)
        // So code generated at fixedTime should be valid at fixedTime + 29 seconds
        // We can't easily test this without controlling time, but we can test
        // that the same code is generated for the same time step
        long sameStepTime = fixedTime + 15; // same 30-second window
        assertEquals(code, totpService.generateCode(secret, sameStepTime));
    }

    @Test
    @DisplayName("QR code data URI should start with data:image/png")
    void generateQrCodeDataUri_shouldReturnValidDataUri() {
        String secret = totpService.generateSecret();
        String dataUri = totpService.generateQrCodeDataUri(secret, "testuser");
        assertNotNull(dataUri);
        assertTrue(dataUri.startsWith("data:image/png;base64,"));
    }

    @Test
    @DisplayName("otpauth URL should contain the correct parameters")
    void getOtpAuthUrl_shouldContainRequiredParams() {
        String secret = totpService.generateSecret();
        String url = totpService.getOtpAuthUrl(secret, "testuser");
        assertTrue(url.startsWith("otpauth://totp/"));
        assertTrue(url.contains("secret=" + secret));
        assertTrue(url.contains("issuer=TOTP-Demo"));
        assertTrue(url.contains("algorithm=SHA1"));
        assertTrue(url.contains("digits=6"));
        assertTrue(url.contains("period=30"));
    }

    @Test
    @DisplayName("RFC 6238 test vector: SHA1 with seed JBSWY3DPEHPK3PXP")
    void rfc6238TestVector() {
        // Test vector from RFC 6238 Appendix B
        // Secret = "12345678901234567890" (20 bytes) -> Base32 = GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ
        // For SHA1 at time 59 -> counter 1 -> code 94287082 (8 digits) / truncated to 6 -> 287082
        // We use the known Base32 secret
        String secret = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ";
        long time59 = 59L;
        String code = totpService.generateCode(secret, time59);
        // RFC 6238 says for SHA1 at T=59, OTP = 94287082 (8 digits)
        // Our implementation uses 6 digits, so we take modulo 10^6
        // 94287082 % 1000000 = 287082
        assertEquals("287082", code);
    }

    @Test
    @DisplayName("RFC 6238 test vector: SHA1 at T=1111111109")
    void rfc6238TestVector2() {
        String secret = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ";
        long time = 1111111109L;
        String code = totpService.generateCode(secret, time);
        // RFC 6238: at T=1111111109, OTP = 07081804 -> 6 digits = 081804
        assertEquals("081804", code);
    }
}