package com.example.totp;

import com.example.totp.repository.UserRepository;
import com.example.totp.service.TotpService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class TotpApplicationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TotpService totpService;

    @BeforeEach
    void setUp() {
        // Reset TOTP for all users before each test
        userRepository.findAll().forEach(user -> {
            if (user.isTotpEnabled()) {
                userRepository.disableTotp(user.getId());
            }
        });
    }

    @Test
    @DisplayName("GET /api/users should return list of users")
    void getUsers_shouldReturnUserList() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(3))))
                .andExpect(jsonPath("$[0].username", notNullValue()))
                .andExpect(jsonPath("$[0].id", notNullValue()));
    }

    @Test
    @DisplayName("GET /api/totp/status should return TOTP status for a user")
    void getStatus_shouldReturnUserStatus() throws Exception {
        mockMvc.perform(get("/api/totp/status?userId=1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId", is(1)))
                .andExpect(jsonPath("$.totpEnabled", is(false)));
    }

    @Test
    @DisplayName("GET /api/totp/status should return 404 for non-existent user")
    void getStatus_nonExistentUser_shouldReturn404() throws Exception {
        mockMvc.perform(get("/api/totp/status?userId=999"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /api/totp/setup should return QR code and secret")
    void setupTotp_shouldReturnQrCodeAndSecret() throws Exception {
        mockMvc.perform(post("/api/totp/setup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\": 1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.secret", notNullValue()))
                .andExpect(jsonPath("$.qrCodeDataUri", startsWith("data:image/png;base64,")))
                .andExpect(jsonPath("$.otpAuthUrl", startsWith("otpauth://totp/")));
    }

    @Test
    @DisplayName("POST /api/totp/setup should fail for already enabled user")
    void setupTotp_alreadyEnabled_shouldFail() throws Exception {
        // First enable TOTP for user 1
        String secret = totpService.generateSecret();
        userRepository.enableTotp(1L, secret);

        mockMvc.perform(post("/api/totp/setup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\": 1}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/totp/verify-setup should enable TOTP with valid code")
    void verifyAndEnable_withValidCode_shouldEnableTotp() throws Exception {
        // Setup: get a secret
        String secret = totpService.generateSecret();
        String code = totpService.generateCode(secret);

        mockMvc.perform(post("/api/totp/verify-setup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\": \"1\", \"code\": \"" + code + "\", \"secret\": \"" + secret + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("TOTP enabled successfully")));

        // Verify TOTP is now enabled
        mockMvc.perform(get("/api/totp/status?userId=1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totpEnabled", is(true)));
    }

    @Test
    @DisplayName("POST /api/totp/verify-setup should fail with invalid code")
    void verifyAndEnable_withInvalidCode_shouldFail() throws Exception {
        String secret = totpService.generateSecret();

        mockMvc.perform(post("/api/totp/verify-setup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\": \"1\", \"code\": \"000000\", \"secret\": \"" + secret + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/totp/verify should validate code for enabled user")
    void verify_withValidCode_shouldSucceed() throws Exception {
        // Enable TOTP first
        String secret = totpService.generateSecret();
        userRepository.enableTotp(1L, secret);
        String code = totpService.generateCode(secret);

        mockMvc.perform(post("/api/totp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\": 1, \"code\": \"" + code + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("Code is valid")));
    }

    @Test
    @DisplayName("POST /api/totp/verify should fail for user without TOTP enabled")
    void verify_withoutTotpEnabled_shouldFail() throws Exception {
        mockMvc.perform(post("/api/totp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\": 1, \"code\": \"123456\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/totp/disable should disable TOTP with valid code")
    void disable_withValidCode_shouldDisableTotp() throws Exception {
        // Enable TOTP first
        String secret = totpService.generateSecret();
        userRepository.enableTotp(1L, secret);
        String code = totpService.generateCode(secret);

        mockMvc.perform(post("/api/totp/disable")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\": 1, \"code\": \"" + code + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("TOTP disabled successfully")));

        // Verify TOTP is now disabled
        mockMvc.perform(get("/api/totp/status?userId=1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totpEnabled", is(false)));
    }

    @Test
    @DisplayName("Full TOTP lifecycle: setup, verify, disable")
    void fullTotpLifecycle() throws Exception {
        // 1. Setup - get secret and QR
        String setupResponse = mockMvc.perform(post("/api/totp/setup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\": 2}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // Extract secret from response
        String secret = setupResponse.split("\"secret\":\"")[1].split("\"")[0];
        String code = totpService.generateCode(secret);

        // 2. Verify and enable
        mockMvc.perform(post("/api/totp/verify-setup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\": \"2\", \"code\": \"" + code + "\", \"secret\": \"" + secret + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("TOTP enabled successfully")));

        // 3. Verify with new code
        String newCode = totpService.generateCode(secret);
        mockMvc.perform(post("/api/totp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\": 2, \"code\": \"" + newCode + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("Code is valid")));

        // 4. Disable
        String disableCode = totpService.generateCode(secret);
        mockMvc.perform(post("/api/totp/disable")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\": 2, \"code\": \"" + disableCode + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("TOTP disabled successfully")));

        // 5. Verify disabled status
        mockMvc.perform(get("/api/totp/status?userId=2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totpEnabled", is(false)));
    }
}