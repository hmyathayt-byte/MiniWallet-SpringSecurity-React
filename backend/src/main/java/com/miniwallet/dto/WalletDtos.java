package com.miniwallet.dto;

import com.miniwallet.entity.enums.TransactionStatus;
import com.miniwallet.entity.enums.TransactionType;
import com.miniwallet.entity.enums.WalletStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class WalletDtos {

    private WalletDtos() {
    }

    public record WalletResponse(
            Long id,
            Long userId,
            String username,
            String fullName,
            String walletNumber,
            BigDecimal balance,
            String currency,
            WalletStatus status,
            boolean isPlatformWallet,
            LocalDateTime updatedAt
    ) {
    }

    public record TransferRequest(
            @NotNull(message = "Sender wallet ID is required")
            Long senderWalletId,

            @NotBlank(message = "Recipient wallet number is required")
            String recipientWalletNumber,

            @NotNull(message = "Transfer amount is required")
            @DecimalMin(value = "100.00", message = "Minimum transfer amount is 100.00 MMK")
            BigDecimal amount,

            @Size(max = 255, message = "Description cannot exceed 255 characters")
            String description,

            // TODO: SECURITY - Enforce unique X-Idempotency-Key header validation
            String idempotencyKey
    ) {
    }

    public record TransactionResponse(
            Long id,
            String referenceCode,
            TransactionType type,
            TransactionStatus status,
            BigDecimal amount,
            BigDecimal platformFee,
            BigDecimal netAmount,
            String currency,
            String description,
            Long senderWalletId,
            String senderWalletNumber,
            String senderUsername,
            Long receiverWalletId,
            String receiverWalletNumber,
            String receiverUsername,
            Long attributedUserId,
            String attributedUsername,
            String attributedFullName,
            String paymentMethod,
            String externalTxLast6,
            boolean hasReceipt,
            String receiptUrl,
            String declineReason,
            String reviewedBy,
            LocalDateTime reviewedAt,
            LocalDateTime createdAt
    ) {
    }
}
