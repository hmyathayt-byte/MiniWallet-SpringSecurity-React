package com.miniwallet.dto;

import com.miniwallet.entity.enums.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class SecurityDtos {

    private SecurityDtos() {
    }

    public record SecurityOverviewResponse(
            long totalAlerts,
            long criticalAlerts,
            long highAlerts,
            long lockedOrBannedUsers,
            long frozenWallets
    ) {
    }

    public record SecurityEventResponse(
            Long id,
            String eventType,
            Severity severity,
            String username,
            String ipAddress,
            String endpoint,
            String details,
            LocalDateTime createdAt
    ) {
    }

    public record SimulateSecurityEventRequest(
            String eventType,
            Severity severity,
            String username,
            String ipAddress,
            String endpoint,
            String details
    ) {
    }

    public record AdminUserWalletResponse(
            Long userId,
            String username,
            String email,
            String fullName,
            Role role,
            AuthProvider authProvider,
            AccountStatus accountStatus,
            int failedLoginAttempts,
            Long walletId,
            String walletNumber,
            WalletStatus walletStatus,
            BigDecimal balance,
            String currency,
            LocalDateTime createdAt
    ) {
    }

    public record UpdateAccountStatusRequest(
            @NotNull(message = "Account status is required")
            AccountStatus status
    ) {
    }

    public record UpdateWalletStatusRequest(
            @NotNull(message = "Wallet status is required")
            WalletStatus status
    ) {
    }
}
