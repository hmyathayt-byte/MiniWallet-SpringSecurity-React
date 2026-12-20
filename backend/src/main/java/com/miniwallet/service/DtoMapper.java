package com.miniwallet.service;

import com.miniwallet.dto.AuthDtos.UserProfileResponse;
import com.miniwallet.dto.SecurityDtos.AdminUserWalletResponse;
import com.miniwallet.dto.SecurityDtos.SecurityEventResponse;
import com.miniwallet.dto.WalletDtos.TransactionResponse;
import com.miniwallet.dto.WalletDtos.WalletResponse;
import com.miniwallet.entity.SecurityEvent;
import com.miniwallet.entity.Transaction;
import com.miniwallet.entity.User;
import com.miniwallet.entity.Wallet;
import com.miniwallet.entity.enums.TransactionType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class DtoMapper {

    public UserProfileResponse toUserProfile(User user, Wallet wallet) {
        return new UserProfileResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getAuthProvider(),
                user.getAccountStatus(),
                wallet != null ? wallet.getId() : null,
                wallet != null ? wallet.getWalletNumber() : null,
                wallet != null ? wallet.getCurrency() : "MMK",
                wallet != null ? wallet.getStatus() : null,
                wallet != null ? wallet.getBalance() : BigDecimal.ZERO,
                user.getCreatedAt()
        );
    }

    public WalletResponse toWalletResponse(Wallet wallet) {
        User user = wallet.getUser();
        return new WalletResponse(
                wallet.getId(),
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                wallet.getWalletNumber(),
                wallet.getBalance(),
                wallet.getCurrency(),
                wallet.getStatus(),
                wallet.isPlatformWallet(),
                wallet.getUpdatedAt()
        );
    }

    public TransactionResponse toTransactionResponse(Transaction tx) {
        Wallet sw = tx.getSenderWallet();
        Wallet rw = tx.getReceiverWallet();
        User attr = tx.getAttributedUser();

        // For DEPOSIT (0 fee), net credited is full amount; for TRANSFER, receiver gets amount and sender pays amount + fee.
        BigDecimal netAmount = tx.getType() == TransactionType.DEPOSIT
                ? tx.getAmount().subtract(tx.getPlatformFee())
                : tx.getAmount().add(tx.getPlatformFee());

        boolean hasReceipt = tx.getReceiptImagePath() != null && !tx.getReceiptImagePath().isBlank();
        String receiptUrl = hasReceipt ? "/api/wallet/transactions/" + tx.getId() + "/receipt" : null;

        return new TransactionResponse(
                tx.getId(),
                tx.getReferenceCode(),
                tx.getType(),
                tx.getStatus(),
                tx.getAmount(),
                tx.getPlatformFee(),
                netAmount,
                rw.getCurrency(),
                tx.getDescription(),
                sw != null ? sw.getId() : null,
                sw != null ? sw.getWalletNumber() : null,
                sw != null ? sw.getUser().getUsername() : null,
                rw.getId(),
                rw.getWalletNumber(),
                rw.getUser().getUsername(),
                attr.getId(),
                attr.getUsername(),
                attr.getFullName(),
                tx.getPaymentMethod(),
                tx.getExternalTxLast6(),
                hasReceipt,
                receiptUrl,
                tx.getDeclineReason(),
                tx.getReviewedBy(),
                tx.getReviewedAt(),
                tx.getCreatedAt()
        );
    }

    public SecurityEventResponse toSecurityEventResponse(SecurityEvent ev) {
        return new SecurityEventResponse(
                ev.getId(),
                ev.getEventType(),
                ev.getSeverity(),
                ev.getUsername(),
                ev.getIpAddress(),
                ev.getEndpoint(),
                ev.getDetails(),
                ev.getCreatedAt()
        );
    }

    public AdminUserWalletResponse toAdminUserWalletResponse(User user, Wallet wallet) {
        return new AdminUserWalletResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getAuthProvider(),
                user.getAccountStatus(),
                user.getFailedLoginAttempts(),
                wallet != null ? wallet.getId() : null,
                wallet != null ? wallet.getWalletNumber() : null,
                wallet != null ? wallet.getStatus() : null,
                wallet != null ? wallet.getBalance() : null,
                wallet != null ? wallet.getCurrency() : "MMK",
                user.getCreatedAt()
        );
    }
}
