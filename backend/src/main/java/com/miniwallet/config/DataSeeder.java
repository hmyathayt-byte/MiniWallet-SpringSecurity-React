package com.miniwallet.config;

import com.miniwallet.entity.*;
import com.miniwallet.entity.enums.*;
import com.miniwallet.repository.*;
import com.miniwallet.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private static final BigDecimal FEE_RATE = new BigDecimal("0.0050");

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PlatformProfileRepository platformProfileRepository;
    private final TransactionRepository transactionRepository;
    private final SecurityEventRepository securityEventRepository;
    private final FileStorageService fileStorageService;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        log.info("Seeding Mini Wallet MMK database with demo users, platform owner, transactions, and security events...");
        LocalDateTime now = LocalDateTime.now();

        // 1. Platform Owner (Single ROLE_BUSINESS account)
        User owner = userRepository.save(User.builder()
                .username("owner")
                .email("owner@miniwallet.mm")
                .password("password123")
                .fullName("Nay Bhone Khant (Platform Owner)")
                .role(Role.ROLE_BUSINESS)
                .authProvider(AuthProvider.LOCAL)
                .accountStatus(AccountStatus.ACTIVE)
                .transactionPin("0000")
                .build());

        Wallet ownerWallet = walletRepository.save(Wallet.builder()
                .user(owner)
                .walletNumber("MW-OWNER-001")
                .balance(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .currency("MMK")
                .status(WalletStatus.ACTIVE)
                .isPlatformWallet(true)
                .build());

        platformProfileRepository.save(PlatformProfile.builder()
                .owner(owner)
                .platformName("MiniWallet Financial MMK")
                .taxId("MM-TIN-2026-00841")
                .feeRate(FEE_RATE)
                .build());

        // 2. Standard Users (ROLE_USER)
        User alice = userRepository.save(User.builder()
                .username("alice")
                .email("alice@miniwallet.mm")
                .password("password123")
                .fullName("Alice Thida")
                .role(Role.ROLE_USER)
                .authProvider(AuthProvider.LOCAL)
                .accountStatus(AccountStatus.ACTIVE)
                .transactionPin("1234")
                .build());
        Wallet aliceWallet = walletRepository.save(Wallet.builder()
                .user(alice)
                .walletNumber("MW-100001")
                .balance(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .currency("MMK")
                .status(WalletStatus.ACTIVE)
                .isPlatformWallet(false)
                .build());

        User bob = userRepository.save(User.builder()
                .username("bob")
                .email("bob@miniwallet.mm")
                .password("password123")
                .fullName("Bob Kyaw")
                .role(Role.ROLE_USER)
                .authProvider(AuthProvider.LOCAL)
                .accountStatus(AccountStatus.ACTIVE)
                .transactionPin("1234")
                .build());
        Wallet bobWallet = walletRepository.save(Wallet.builder()
                .user(bob)
                .walletNumber("MW-100002")
                .balance(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .currency("MMK")
                .status(WalletStatus.ACTIVE)
                .isPlatformWallet(false)
                .build());

        User charlie = userRepository.save(User.builder()
                .username("charlie")
                .email("charlie@miniwallet.mm")
                .password("password123")
                .fullName("Charlie Htet")
                .role(Role.ROLE_USER)
                .authProvider(AuthProvider.LOCAL)
                .accountStatus(AccountStatus.ACTIVE)
                .transactionPin("1234")
                .build());
        Wallet charlieWallet = walletRepository.save(Wallet.builder()
                .user(charlie)
                .walletNumber("MW-100003")
                .balance(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .currency("MMK")
                .status(WalletStatus.ACTIVE)
                .isPlatformWallet(false)
                .build());

        // 3. Security Admin (ROLE_SEC_ADMIN)
        userRepository.save(User.builder()
                .username("secadmin")
                .email("secadmin@miniwallet.mm")
                .password("password123")
                .fullName("SecAdmin Nandar")
                .role(Role.ROLE_SEC_ADMIN)
                .authProvider(AuthProvider.LOCAL)
                .accountStatus(AccountStatus.ACTIVE)
                .transactionPin("9999")
                .build());

        // 4. Seeded Confirmed Local Deposits (0.00 MMK deposit fee)
        seedDeposit(aliceWallet, new BigDecimal("1500000.00"), "KBZPay", "842109",
                "KBZPay Top-Up", TransactionStatus.COMPLETED, null, owner.getUsername(), now.minusDays(12));
        seedDeposit(aliceWallet, new BigDecimal("900000.00"), "WavePay", "319402",
                "WavePay Wallet Reload", TransactionStatus.COMPLETED, null, owner.getUsername(), now.minusDays(8));
        seedDeposit(bobWallet, new BigDecimal("1100000.00"), "CB Pay", "550182",
                "CB Pay Deposit", TransactionStatus.COMPLETED, null, owner.getUsername(), now.minusDays(11));
        seedDeposit(charlieWallet, new BigDecimal("700000.00"), "AYA Pay", "774011",
                "AYA Pay Initial Funding", TransactionStatus.COMPLETED, null, owner.getUsername(), now.minusDays(10));

        // 5. Seeded Transfers (0.5% platform fee credited to MW-OWNER-001)
        // Alice: 4 high-value transfers -> highest total profit & highest volume
        seedTransfer(aliceWallet, bobWallet, ownerWallet, new BigDecimal("450000.00"),
                "Wholesale invoice settlement", TransactionStatus.COMPLETED, now.minusDays(7));
        seedTransfer(aliceWallet, charlieWallet, ownerWallet, new BigDecimal("320000.00"),
                "Design retainer payout", TransactionStatus.COMPLETED, now.minusDays(6));
        seedTransfer(aliceWallet, bobWallet, ownerWallet, new BigDecimal("240000.00"),
                "Rapid vendor payment", TransactionStatus.FLAGGED, now.minusDays(4));
        seedTransfer(aliceWallet, charlieWallet, ownerWallet, new BigDecimal("150000.00"),
                "Equipment reimbursement", TransactionStatus.COMPLETED, now.minusDays(3));

        // Bob: 7 frequent transfers -> highest transaction count (8 settled total)
        seedTransfer(bobWallet, aliceWallet, ownerWallet, new BigDecimal("120000.00"),
                "Shared office rent split", TransactionStatus.COMPLETED, now.minusDays(6).plusHours(2));
        seedTransfer(bobWallet, charlieWallet, ownerWallet, new BigDecimal("95000.00"),
                "Courier & logistics fee", TransactionStatus.COMPLETED, now.minusDays(5));
        seedTransfer(bobWallet, aliceWallet, ownerWallet, new BigDecimal("85000.00"),
                "Cloud hosting share", TransactionStatus.COMPLETED, now.minusDays(5).plusHours(4));
        seedTransfer(bobWallet, charlieWallet, ownerWallet, new BigDecimal("70000.00"),
                "Team lunch catering", TransactionStatus.COMPLETED, now.minusDays(4).plusHours(3));
        seedTransfer(bobWallet, aliceWallet, ownerWallet, new BigDecimal("65000.00"),
                "Inventory restock", TransactionStatus.COMPLETED, now.minusDays(3).plusHours(2));
        seedTransfer(bobWallet, charlieWallet, ownerWallet, new BigDecimal("75000.00"),
                "Subscription split", TransactionStatus.COMPLETED, now.minusDays(2).minusHours(4));
        seedTransfer(bobWallet, aliceWallet, ownerWallet, new BigDecimal("50000.00"),
                "Utility bill contribution", TransactionStatus.COMPLETED, now.minusDays(2));

        // Charlie: 3 transfers -> lowest count/profit, most recent activity (-2 hours)
        seedTransfer(charlieWallet, bobWallet, ownerWallet, new BigDecimal("90000.00"),
                "Freelance QA payout", TransactionStatus.COMPLETED, now.minusDays(3).plusHours(5));
        seedTransfer(charlieWallet, aliceWallet, ownerWallet, new BigDecimal("80000.00"),
                "Print materials order", TransactionStatus.COMPLETED, now.minusDays(1));
        seedTransfer(charlieWallet, bobWallet, ownerWallet, new BigDecimal("60000.00"),
                "Late-night settlement", TransactionStatus.FLAGGED, now.minusHours(2));

        // 6. Seeded Pending & Declined Local Payment Deposits (Awaiting Owner Review / History)
        seedDeposit(aliceWallet, new BigDecimal("250000.00"), "KBZPay", "992341",
                "KBZPay Top-Up awaiting owner review", TransactionStatus.PENDING, null, null, now.minusMinutes(45));
        seedDeposit(bobWallet, new BigDecimal("150000.00"), "WavePay", "663104",
                "WavePay Top-Up awaiting owner review", TransactionStatus.PENDING, null, null, now.minusMinutes(15));
        seedDeposit(charlieWallet, new BigDecimal("100000.00"), "CB Pay", "112233",
                "CB Pay deposit submission", TransactionStatus.DECLINED,
                "Last 6 digits (112233) did not match the attached CB Pay receipt screenshot.",
                owner.getUsername(), now.minusDays(1).minusHours(3));

        walletRepository.saveAll(List.of(ownerWallet, aliceWallet, bobWallet, charlieWallet));

        // 7. Seeded Security Events (10 realistic events across LOW, MEDIUM, HIGH, CRITICAL)
        List<SecurityEvent> events = List.of(
                SecurityEvent.builder()
                        .eventType("LOGIN_FAILED")
                        .severity(Severity.LOW)
                        .username("bob")
                        .ipAddress("103.42.112.18")
                        .endpoint("/api/auth/login")
                        .details("Single invalid password attempt from Yangon residential IP")
                        .createdAt(now.minusDays(5))
                        .build(),
                SecurityEvent.builder()
                        .eventType("OTP_MISMATCH")
                        .severity(Severity.LOW)
                        .username("charlie")
                        .ipAddress("103.42.118.44")
                        .endpoint("/api/auth/forgot-password/verify-otp")
                        .details("Incorrect 6-digit email OTP entered on first attempt")
                        .createdAt(now.minusDays(4).minusHours(5))
                        .build(),
                SecurityEvent.builder()
                        .eventType("ACCESS_DENIED")
                        .severity(Severity.MEDIUM)
                        .username("alice")
                        .ipAddress("172.16.0.42")
                        .endpoint("/api/business/overview")
                        .details("ROLE_USER attempted access to Platform Owner analytics endpoint")
                        .createdAt(now.minusDays(3).minusHours(2))
                        .build(),
                SecurityEvent.builder()
                        .eventType("CSRF_MISMATCH")
                        .severity(Severity.MEDIUM)
                        .username("bob")
                        .ipAddress("198.51.100.77")
                        .endpoint("/api/wallet/transfer")
                        .details("Missing or stale X-XSRF-TOKEN header during simulated form replay")
                        .createdAt(now.minusDays(2).minusHours(8))
                        .build(),
                SecurityEvent.builder()
                        .eventType("RATE_LIMIT_EXCEEDED")
                        .severity(Severity.MEDIUM)
                        .username("anonymous")
                        .ipAddress("45.134.26.91")
                        .endpoint("/api/auth/register/send-otp")
                        .details("Burst OTP requests exceeded 5/min threshold from external proxy")
                        .createdAt(now.minusDays(2).minusHours(1))
                        .build(),
                SecurityEvent.builder()
                        .eventType("IDOR_ATTEMPT")
                        .severity(Severity.HIGH)
                        .username("charlie")
                        .ipAddress("103.85.105.12")
                        .endpoint("/api/wallet/user/2")
                        .details("Attempted horizontal access to Bob's wallet balance via userId enumeration")
                        .createdAt(now.minusDays(1).minusHours(6))
                        .build(),
                SecurityEvent.builder()
                        .eventType("VELOCITY_ALERT")
                        .severity(Severity.HIGH)
                        .username("alice")
                        .ipAddress("103.21.58.204")
                        .endpoint("/api/wallet/transfer")
                        .details("Cumulative MMK outbound transfers exceeded 1,000,000 MMK in rolling window")
                        .createdAt(now.minusHours(14))
                        .build(),
                SecurityEvent.builder()
                        .eventType("SUSPICIOUS_RECEIPT_UPLOAD")
                        .severity(Severity.HIGH)
                        .username("charlie")
                        .ipAddress("103.85.105.12")
                        .endpoint("/api/wallet/deposit")
                        .details("Duplicate external last-6-digits pattern flagged for manual owner verification")
                        .createdAt(now.minusHours(6))
                        .build(),
                SecurityEvent.builder()
                        .eventType("TOKEN_REUSE")
                        .severity(Severity.CRITICAL)
                        .username("bob")
                        .ipAddress("185.220.101.33")
                        .endpoint("/api/auth/refresh")
                        .details("Previously rotated refresh token replayed from known Tor exit node")
                        .createdAt(now.minusHours(3))
                        .build(),
                SecurityEvent.builder()
                        .eventType("PRIVILEGE_ESCALATION_ATTEMPT")
                        .severity(Severity.CRITICAL)
                        .username("unknown_actor")
                        .ipAddress("91.199.212.52")
                        .endpoint("/api/admin/security/users/2/status")
                        .details("Forged JWT claim 'role=ROLE_SEC_ADMIN' rejected at containment gateway")
                        .createdAt(now.minusMinutes(25))
                        .build()
        );
        securityEventRepository.saveAll(events);

        log.info("Database seeded successfully. Owner revenue wallet balance: {} MMK", ownerWallet.getBalance());
    }

    private void seedDeposit(
            Wallet targetWallet,
            BigDecimal amount,
            String paymentMethod,
            String last6Digits,
            String description,
            TransactionStatus status,
            String declineReason,
            String reviewedBy,
            LocalDateTime createdAt
    ) {
        BigDecimal normalizedAmount = amount.setScale(2, RoundingMode.HALF_UP);
        if (status == TransactionStatus.COMPLETED) {
            // Deposits have 0.00 fee; full amount is credited
            targetWallet.setBalance(targetWallet.getBalance().add(normalizedAmount));
        }

        String refCode = String.format("DEP-%s-%s",
                createdAt.toLocalDate().toString().replace("-", ""),
                last6Digits);

        String receiptFile = "seed-receipt-" + last6Digits + ".svg";
        fileStorageService.storeSeededSvgReceipt(
                receiptFile,
                buildSampleReceiptSvg(paymentMethod, last6Digits, normalizedAmount, targetWallet.getUser().getFullName(), status.name())
        );

        Transaction tx = Transaction.builder()
                .referenceCode(refCode)
                .senderWallet(null)
                .receiverWallet(targetWallet)
                .attributedUser(targetWallet.getUser())
                .amount(normalizedAmount)
                .platformFee(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .type(TransactionType.DEPOSIT)
                .status(status)
                .description(description)
                .paymentMethod(paymentMethod)
                .externalTxLast6(last6Digits)
                .receiptImagePath(receiptFile)
                .declineReason(declineReason)
                .reviewedBy(reviewedBy)
                .reviewedAt(reviewedBy != null ? createdAt.plusMinutes(12) : null)
                .createdAt(createdAt)
                .build();

        transactionRepository.save(tx);
    }

    private void seedTransfer(
            Wallet senderWallet,
            Wallet receiverWallet,
            Wallet ownerWallet,
            BigDecimal amount,
            String description,
            TransactionStatus status,
            LocalDateTime createdAt
    ) {
        BigDecimal normalizedAmount = amount.setScale(2, RoundingMode.HALF_UP);
        BigDecimal fee = normalizedAmount.multiply(FEE_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalDebit = normalizedAmount.add(fee);

        senderWallet.setBalance(senderWallet.getBalance().subtract(totalDebit));
        receiverWallet.setBalance(receiverWallet.getBalance().add(normalizedAmount));
        ownerWallet.setBalance(ownerWallet.getBalance().add(fee));

        long seq = transactionRepository.count() + 1001;
        String refCode = String.format("TRF-%s-%04d",
                createdAt.toLocalDate().toString().replace("-", ""),
                seq);

        Transaction tx = Transaction.builder()
                .referenceCode(refCode)
                .senderWallet(senderWallet)
                .receiverWallet(receiverWallet)
                .attributedUser(senderWallet.getUser())
                .amount(normalizedAmount)
                .platformFee(fee)
                .type(TransactionType.TRANSFER)
                .status(status)
                .description(description)
                .createdAt(createdAt)
                .build();

        transactionRepository.save(tx);
    }

    private String buildSampleReceiptSvg(
            String paymentMethod,
            String last6,
            BigDecimal amount,
            String senderName,
            String statusLabel
    ) {
        String safeMethod = escapeXml(paymentMethod);
        String safeName = escapeXml(senderName);
        String formattedAmount = String.format("%,.2f MMK", amount);
        return """
                <svg xmlns="http://www.w3.org/2000/svg" width="460" height="320" viewBox="0 0 460 320">
                  <defs>
                    <linearGradient id="bg" x1="0" y1="0" x2="1" y2="1">
                      <stop offset="0%%" stop-color="#0f172a"/>
                      <stop offset="100%%" stop-color="#1e293b"/>
                    </linearGradient>
                  </defs>
                  <rect width="460" height="320" rx="16" fill="url(#bg)"/>
                  <rect x="20" y="20" width="420" height="280" rx="12" fill="#0b1120" stroke="#334155" stroke-width="1.5"/>
                  <text x="40" y="56" fill="#38bdf8" font-family="monospace, sans-serif" font-size="14" font-weight="bold">LOCAL PAYMENT RECEIPT SLIP</text>
                  <text x="40" y="84" fill="#f8fafc" font-family="sans-serif" font-size="22" font-weight="bold">%s</text>
                  <line x1="40" y1="102" x2="420" y2="102" stroke="#1e293b" stroke-width="1.5"/>
                  <text x="40" y="136" fill="#94a3b8" font-family="sans-serif" font-size="13">Amount Paid</text>
                  <text x="420" y="136" text-anchor="end" fill="#10b981" font-family="monospace, sans-serif" font-size="18" font-weight="bold">%s</text>
                  <text x="40" y="172" fill="#94a3b8" font-family="sans-serif" font-size="13">Transaction ID (Last 6 Digits)</text>
                  <text x="420" y="172" text-anchor="end" fill="#f8fafc" font-family="monospace, sans-serif" font-size="16" font-weight="bold">••••••%s</text>
                  <text x="40" y="208" fill="#94a3b8" font-family="sans-serif" font-size="13">Payer Name</text>
                  <text x="420" y="208" text-anchor="end" fill="#e2e8f0" font-family="sans-serif" font-size="14">%s</text>
                  <text x="40" y="244" fill="#94a3b8" font-family="sans-serif" font-size="13">Currency / Fee</text>
                  <text x="420" y="244" text-anchor="end" fill="#e2e8f0" font-family="sans-serif" font-size="14">MMK (0.00 Fee)</text>
                  <rect x="40" y="262" width="380" height="24" rx="6" fill="#1e293b"/>
                  <text x="230" y="278" text-anchor="middle" fill="#cbd5e1" font-family="monospace, sans-serif" font-size="11">SEEDED VERIFICATION RECEIPT • %s</text>
                </svg>
                """.formatted(safeMethod, formattedAmount, last6, safeName, statusLabel);
    }

    private String escapeXml(String input) {
        return input.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
