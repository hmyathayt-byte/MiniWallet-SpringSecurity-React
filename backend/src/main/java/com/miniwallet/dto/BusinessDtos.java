package com.miniwallet.dto;

import com.miniwallet.entity.enums.AccountStatus;
import com.miniwallet.entity.enums.WalletStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class BusinessDtos {

    private BusinessDtos() {
    }

    public record BusinessOverviewResponse(
            String platformName,
            String taxId,
            BigDecimal feeRate,
            String currency,
            String ownerUsername,
            String ownerWalletNumber,
            BigDecimal ownerWalletBalance,
            BigDecimal totalLifetimeProfit,
            BigDecimal totalVolumeProcessed,
            long totalTransactionCount,
            long pendingDepositCount,
            long flaggedTransactionCount
    ) {
    }

    public record UserProfitSummaryResponse(
            Long userId,
            String username,
            String fullName,
            String walletNumber,
            WalletStatus walletStatus,
            AccountStatus accountStatus,
            long transactionCount,
            BigDecimal totalVolume,
            BigDecimal totalProfit,
            BigDecimal avgFeePerTx,
            LocalDateTime lastTransactionAt
    ) {
    }

    public record DeclineDepositRequest(
            @NotBlank(message = "A decline reason is required")
            @Size(max = 500, message = "Decline reason cannot exceed 500 characters")
            String reason
    ) {
    }
}
