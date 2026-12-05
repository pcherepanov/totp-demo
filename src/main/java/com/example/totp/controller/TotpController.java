package com.example.totp.controller;

import com.example.totp.model.TotpEnableResponse;
import com.example.totp.model.TotpVerifyRequest;
import com.example.totp.model.User;
import com.example.totp.repository.UserRepository;
import com.example.totp.service.TotpService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/totp")
public class TotpController {

    private final TotpService totpService;
    private final UserRepository userRepository;

    public TotpController(TotpService totpService, UserRepository userRepository) {
        this.totpService = totpService;
        this.userRepository = userRepository;
    }

    /**
     * Step 1: Generate a secret and return QR code + otpauth URL.
     * Does NOT persist the secret yet — it's returned to the client
     * and only saved after successful verification.
     */
    @PostMapping("/setup")
    public ResponseEntity<?> setupTotp(@RequestBody Map<String, Long> request) {
        Long userId = request.get("userId");
        if (userId == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "userId is required"));
        }

        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "User not found"));
        }

        if (user.isTotpEnabled()) {
            return ResponseEntity.badRequest().body(Map.of("error", "TOTP is already enabled for this user"));
        }

        String secret = totpService.generateSecret();
        String qrCode = totpService.generateQrCodeDataUri(secret, user.getUsername());
        String otpAuthUrl = totpService.getOtpAuthUrl(secret, user.getUsername());

        return ResponseEntity.ok(new TotpEnableResponse(secret, qrCode, otpAuthUrl));
    }

    /**
     * Step 2: Verify the code and enable TOTP for the user.
     */
    @PostMapping("/enable")
    public ResponseEntity<?> enableTotp(@RequestBody TotpVerifyRequest request) {
        if (request.getUserId() == null || request.getCode() == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "userId and code are required"));
        }

        User user = userRepository.findById(request.getUserId()).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "User not found"));
        }

        if (user.isTotpEnabled()) {
            return ResponseEntity.badRequest().body(Map.of("error", "TOTP is already enabled"));
        }

        // The secret must have been provided in the setup step.
        // We need the secret to verify. The client must send the secret back.
        // We'll store the secret temporarily or require it in the request.
        // For simplicity, let's check if there's a pending secret.
        // Actually, we need to adjust: the client sends the secret along with the code.
        return ResponseEntity.badRequest().body(Map.of("error", "Use /api/totp/verify-setup instead"));
    }

    /**
     * Verify code and enable TOTP (used during initial setup).
     * Expects userId, code, and secret in the request body.
     */
    @PostMapping("/verify-setup")
    public ResponseEntity<?> verifyAndEnable(@RequestBody Map<String, String> request) {
        String userIdStr = request.get("userId");
        String code = request.get("code");
        String secret = request.get("secret");

        if (userIdStr == null || code == null || secret == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "userId, code, and secret are required"));
        }

        Long userId = Long.parseLong(userIdStr);
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "User not found"));
        }

        if (user.isTotpEnabled()) {
            return ResponseEntity.badRequest().body(Map.of("error", "TOTP is already enabled"));
        }

        if (totpService.verifyCode(secret, code)) {
            userRepository.enableTotp(userId, secret);
            return ResponseEntity.ok(Map.of("message", "TOTP enabled successfully"));
        } else {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid code"));
        }
    }

    /**
     * Verify a TOTP code for a user who already has TOTP enabled.
     */
    @PostMapping("/verify")
    public ResponseEntity<?> verify(@RequestBody TotpVerifyRequest request) {
        if (request.getUserId() == null || request.getCode() == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "userId and code are required"));
        }

        User user = userRepository.findById(request.getUserId()).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "User not found"));
        }

        if (!user.isTotpEnabled() || user.getTotpSecret() == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "TOTP is not enabled for this user"));
        }

        if (totpService.verifyCode(user.getTotpSecret(), request.getCode())) {
            return ResponseEntity.ok(Map.of("message", "Code is valid"));
        } else {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid code"));
        }
    }

    /**
     * Verify code and disable TOTP for a user.
     */
    @PostMapping("/disable")
    public ResponseEntity<?> disable(@RequestBody TotpVerifyRequest request) {
        if (request.getUserId() == null || request.getCode() == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "userId and code are required"));
        }

        User user = userRepository.findById(request.getUserId()).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "User not found"));
        }

        if (!user.isTotpEnabled() || user.getTotpSecret() == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "TOTP is not enabled for this user"));
        }

        if (totpService.verifyCode(user.getTotpSecret(), request.getCode())) {
            userRepository.disableTotp(request.getUserId());
            return ResponseEntity.ok(Map.of("message", "TOTP disabled successfully"));
        } else {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid code"));
        }
    }

    /**
     * Get TOTP status for a user.
     */
    @GetMapping("/status")
    public ResponseEntity<?> getStatus(@RequestParam Long userId) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "User not found"));
        }

        return ResponseEntity.ok(Map.of(
                "userId", user.getId(),
                "username", user.getUsername(),
                "totpEnabled", user.isTotpEnabled()
        ));
    }
}