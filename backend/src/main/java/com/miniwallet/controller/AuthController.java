package com.miniwallet.controller;

import com.miniwallet.dto.AuthDtos.*;
import com.miniwallet.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// TODO: SECURITY - Map /api/auth/** to a dedicated public/rate-limited SecurityFilterChain
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register/send-otp")
    public ResponseEntity<OtpDispatchResponse> sendSignupOtp(@Valid @RequestBody SendSignupOtpRequest request) {
        return ResponseEntity.ok(authService.sendSignupOtp(request));
    }

    @PostMapping("/register")
    public ResponseEntity<UserProfileResponse> register(@Valid @RequestBody RegisterRequest request) {
        // TODO: SECURITY - Hash password with BCrypt & check against compromised password database
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<UserProfileResponse> login(@Valid @RequestBody LoginRequest request) {
        // TODO: SECURITY - Replace plain-text lookup with Spring Security AuthenticationManager + JWT + Refresh Token
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/forgot-password/send-otp")
    public ResponseEntity<OtpDispatchResponse> sendForgotPasswordOtp(
            @Valid @RequestBody ForgotPasswordSendOtpRequest request
    ) {
        return ResponseEntity.ok(authService.sendForgotPasswordOtp(request));
    }

    @PostMapping("/forgot-password/verify-otp")
    public ResponseEntity<SimpleMessageResponse> verifyForgotPasswordOtp(@Valid @RequestBody VerifyOtpRequest request) {
        return ResponseEntity.ok(authService.verifyForgotPasswordOtp(request));
    }

    @PostMapping("/forgot-password/reset")
    public ResponseEntity<SimpleMessageResponse> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        return ResponseEntity.ok(authService.resetPassword(request));
    }

    @GetMapping("/demo-users")
    public ResponseEntity<List<UserProfileResponse>> getDemoUsers() {
        // TODO: SECURITY - Disable or restrict demo persona listing in production profiles
        return ResponseEntity.ok(authService.getDemoUsers());
    }
}
