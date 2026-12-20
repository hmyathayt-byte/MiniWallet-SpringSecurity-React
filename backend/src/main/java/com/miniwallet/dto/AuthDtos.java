package com.miniwallet.dto;

import com.miniwallet.entity.enums.AccountStatus;
import com.miniwallet.entity.enums.AuthProvider;
import com.miniwallet.entity.enums.Role;
import com.miniwallet.entity.enums.WalletStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank(message = "Username is required")
            String username,
            @NotBlank(message = "Password is required")
            String password
    ) {
    }

    public record SendSignupOtpRequest(
            @NotBlank(message = "Username is required")
            @Size(min = 3, max = 32, message = "Username must be 3-32 characters")
            @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "Username can only contain letters, numbers, dots, underscores, or hyphens")
            String username,

            @NotBlank(message = "Email is required")
            @Email(message = "Please enter a valid email address")
            String email,

            @NotBlank(message = "Full name is required")
            @Size(min = 2, max = 100, message = "Full name must be 2-100 characters")
            String fullName,

            @NotBlank(message = "Password is required")
            @Size(min = 6, max = 100, message = "Password must be at least 6 characters")
            String password
    ) {
    }

    public record RegisterRequest(
            @NotBlank(message = "Username is required")
            @Size(min = 3, max = 32, message = "Username must be 3-32 characters")
            @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "Username can only contain letters, numbers, dots, underscores, or hyphens")
            String username,

            @NotBlank(message = "Email is required")
            @Email(message = "Please enter a valid email address")
            String email,

            @NotBlank(message = "Full name is required")
            @Size(min = 2, max = 100, message = "Full name must be 2-100 characters")
            String fullName,

            @NotBlank(message = "Password is required")
            @Size(min = 6, max = 100, message = "Password must be at least 6 characters")
            String password,

            @NotBlank(message = "6-digit email verification OTP is required")
            @Pattern(regexp = "^\\d{6}$", message = "OTP must be 6 digits")
            String otpCode
    ) {
    }

    public record ForgotPasswordSendOtpRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Please enter a valid email address")
            String email
    ) {
    }

    public record VerifyOtpRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Please enter a valid email address")
            String email,

            @NotBlank(message = "OTP code is required")
            @Pattern(regexp = "^\\d{6}$", message = "OTP must be 6 digits")
            String otpCode
    ) {
    }

    public record ResetPasswordRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Please enter a valid email address")
            String email,

            @NotBlank(message = "OTP code is required")
            @Pattern(regexp = "^\\d{6}$", message = "OTP must be 6 digits")
            String otpCode,

            @NotBlank(message = "New password is required")
            @Size(min = 6, max = 100, message = "New password must be at least 6 characters")
            String newPassword
    ) {
    }

    public record OtpDispatchResponse(
            String message,
            String email,
            String purpose,
            long expiresInSeconds,
            // TODO: SECURITY - Remove devOtpPreview in production and deliver solely via SMTP / JavaMailSender
            String devOtpPreview
    ) {
    }

    public record SimpleMessageResponse(String message) {
    }

    public record UserProfileResponse(
            Long id,
            String username,
            String email,
            String fullName,
            Role role,
            AuthProvider authProvider,
            AccountStatus accountStatus,
            Long walletId,
            String walletNumber,
            String currency,
            WalletStatus walletStatus,
            BigDecimal balance,
            LocalDateTime createdAt
    ) {
    }
    public record AuthResponse(
            String accessToken,
            String tokenType,
            long expiresIn,
            UserProfileResponse user
    ) {}   
}
