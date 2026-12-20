package com.miniwallet.service;

import com.miniwallet.dto.WalletDtos.TransactionResponse;
import com.miniwallet.dto.WalletDtos.TransferRequest;
import com.miniwallet.entity.PlatformProfile;
import com.miniwallet.entity.Transaction;
import com.miniwallet.entity.User;
import com.miniwallet.entity.Wallet;
import com.miniwallet.entity.enums.*;
import com.miniwallet.exception.BadRequestException;
import com.miniwallet.exception.ForbiddenActionException;
import com.miniwallet.repository.PlatformProfileRepository;
import com.miniwallet.repository.TransactionRepository;
import com.miniwallet.repository.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

    @Mock
    private WalletRepository walletRepository;
    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private PlatformProfileRepository platformProfileRepository;
    @Mock
    private FileStorageService fileStorageService;

    private WalletService walletService;
    private User alice;
    private User bob;
    private User owner;
    private Wallet aliceWallet;
    private Wallet bobWallet;
    private Wallet ownerWallet;

    @BeforeEach
    void setUp() {
        walletService = new WalletService(
                walletRepository,
                transactionRepository,
                platformProfileRepository,
                fileStorageService,
                new DtoMapper()
        );

        alice = User.builder().id(1L).username("alice").fullName("Alice Thida").role(Role.ROLE_USER)
                .accountStatus(AccountStatus.ACTIVE).build();
        bob = User.builder().id(2L).username("bob").fullName("Bob Kyaw").role(Role.ROLE_USER)
                .accountStatus(AccountStatus.ACTIVE).build();
        owner = User.builder().id(3L).username("owner").fullName("Owner").role(Role.ROLE_BUSINESS)
                .accountStatus(AccountStatus.ACTIVE).build();

        aliceWallet = Wallet.builder().id(10L).user(alice).walletNumber("MW-100001")
                .balance(new BigDecimal("100000.00")).currency("MMK").status(WalletStatus.ACTIVE).build();
        bobWallet = Wallet.builder().id(20L).user(bob).walletNumber("MW-100002")
                .balance(new BigDecimal("50000.00")).currency("MMK").status(WalletStatus.ACTIVE).build();
        ownerWallet = Wallet.builder().id(30L).user(owner).walletNumber("MW-OWNER-001")
                .balance(new BigDecimal("0.00")).currency("MMK").status(WalletStatus.ACTIVE)
                .isPlatformWallet(true).build();
    }

    @Test
    void transfer_shouldDeductAmountPlusHalfPercentFeeAndCreditOwner() {
        when(walletRepository.findByIdWithUser(10L)).thenReturn(Optional.of(aliceWallet));
        when(walletRepository.findByWalletNumberWithUser("MW-100002")).thenReturn(Optional.of(bobWallet));
        when(walletRepository.findByIsPlatformWalletTrue()).thenReturn(Optional.of(ownerWallet));
        when(platformProfileRepository.findFirstWithOwner()).thenReturn(Optional.of(
                PlatformProfile.builder().owner(owner).feeRate(new BigDecimal("0.0050")).build()));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> {
            Transaction tx = inv.getArgument(0);
            tx.setId(99L);
            return tx;
        });

        // 15,500 * 0.005 = 77.50 MMK fee
        TransferRequest req = new TransferRequest(10L, "MW-100002", new BigDecimal("15500.00"), "Lunch", null);
        TransactionResponse res = walletService.transfer(req);

        assertEquals(new BigDecimal("15500.00"), res.amount());
        assertEquals(new BigDecimal("77.50"), res.platformFee());
        assertEquals(new BigDecimal("84422.50"), aliceWallet.getBalance());
        assertEquals(new BigDecimal("65500.00"), bobWallet.getBalance());
        assertEquals(new BigDecimal("77.50"), ownerWallet.getBalance());
        assertEquals(TransactionStatus.COMPLETED, res.status());
    }

    @Test
    void transfer_shouldFailWhenInsufficientBalanceIncludingFee() {
        aliceWallet.setBalance(new BigDecimal("10000.00"));
        when(walletRepository.findByIdWithUser(10L)).thenReturn(Optional.of(aliceWallet));
        when(walletRepository.findByWalletNumberWithUser("MW-100002")).thenReturn(Optional.of(bobWallet));
        when(walletRepository.findByIsPlatformWalletTrue()).thenReturn(Optional.of(ownerWallet));
        when(platformProfileRepository.findFirstWithOwner()).thenReturn(Optional.empty());

        // 10,000 + 50 fee = 10,050 required > 10,000 available
        TransferRequest req = new TransferRequest(10L, "MW-100002", new BigDecimal("10000.00"), "Test", null);
        assertThrows(BadRequestException.class, () -> walletService.transfer(req));
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void transfer_shouldFailWhenRecipientWalletIsFrozen() {
        bobWallet.setStatus(WalletStatus.FROZEN);
        when(walletRepository.findByIdWithUser(10L)).thenReturn(Optional.of(aliceWallet));
        when(walletRepository.findByWalletNumberWithUser("MW-100002")).thenReturn(Optional.of(bobWallet));

        TransferRequest req = new TransferRequest(10L, "MW-100002", new BigDecimal("1000.00"), "Test", null);
        assertThrows(ForbiddenActionException.class, () -> walletService.transfer(req));
    }

    @Test
    void submitLocalDeposit_shouldCreatePendingTransactionWithZeroFeeAndNotCreditBalance() {
        when(walletRepository.findByIdWithUser(10L)).thenReturn(Optional.of(aliceWallet));
        when(fileStorageService.storeReceiptImage(any())).thenReturn("receipt-test.png");
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> {
            Transaction tx = inv.getArgument(0);
            tx.setId(101L);
            return tx;
        });

        MockMultipartFile file = new MockMultipartFile("receipt", "slip.png", "image/png", new byte[]{1, 2, 3});
        TransactionResponse res = walletService.submitLocalDeposit(
                10L, new BigDecimal("250000.00"), "KBZPay", "482910", "Topup", file);

        assertEquals(TransactionType.DEPOSIT, res.type());
        assertEquals(TransactionStatus.PENDING, res.status());
        assertEquals(new BigDecimal("0.00"), res.platformFee());
        assertEquals(new BigDecimal("250000.00"), res.amount());
        assertEquals("KBZPay", res.paymentMethod());
        assertEquals("482910", res.externalTxLast6());
        assertEquals(new BigDecimal("100000.00"), aliceWallet.getBalance());
    }
}
