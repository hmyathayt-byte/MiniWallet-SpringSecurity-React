package com.miniwallet.service;

import com.miniwallet.dto.BusinessDtos.UserProfitSummaryResponse;
import com.miniwallet.dto.WalletDtos.TransactionResponse;
import com.miniwallet.entity.PlatformProfile;
import com.miniwallet.entity.Transaction;
import com.miniwallet.entity.User;
import com.miniwallet.entity.Wallet;
import com.miniwallet.entity.enums.*;
import com.miniwallet.repository.PlatformProfileRepository;
import com.miniwallet.repository.TransactionRepository;
import com.miniwallet.repository.UserRepository;
import com.miniwallet.repository.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BusinessServiceTest {

    @Mock
    private PlatformProfileRepository platformProfileRepository;
    @Mock
    private WalletRepository walletRepository;
    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private UserRepository userRepository;

    private BusinessService businessService;
    private User owner;
    private User alice;
    private User bob;
    private Wallet aliceWallet;
    private Wallet bobWallet;

    @BeforeEach
    void setUp() {
        businessService = new BusinessService(
                platformProfileRepository,
                walletRepository,
                transactionRepository,
                userRepository,
                new DtoMapper()
        );

        owner = User.builder().id(1L).username("owner").role(Role.ROLE_BUSINESS).accountStatus(AccountStatus.ACTIVE).build();
        alice = User.builder().id(2L).username("alice").fullName("Alice Thida").role(Role.ROLE_USER).accountStatus(AccountStatus.ACTIVE).build();
        bob = User.builder().id(3L).username("bob").fullName("Bob Kyaw").role(Role.ROLE_USER).accountStatus(AccountStatus.ACTIVE).build();

        aliceWallet = Wallet.builder().id(10L).user(alice).walletNumber("MW-100001")
                .balance(new BigDecimal("100000.00")).currency("MMK").status(WalletStatus.ACTIVE).build();
        bobWallet = Wallet.builder().id(20L).user(bob).walletNumber("MW-100002")
                .balance(new BigDecimal("50000.00")).currency("MMK").status(WalletStatus.ACTIVE).build();
    }

    @Test
    void confirmDeposit_shouldCreditFullAmountWithZeroFee() {
        Transaction pendingDeposit = Transaction.builder()
                .id(50L)
                .referenceCode("DEP-20261217-123456")
                .receiverWallet(aliceWallet)
                .attributedUser(alice)
                .amount(new BigDecimal("300000.00"))
                .platformFee(new BigDecimal("0.00"))
                .type(TransactionType.DEPOSIT)
                .status(TransactionStatus.PENDING)
                .paymentMethod("KBZPay")
                .externalTxLast6("123456")
                .receiptImagePath("slip.png")
                .build();

        when(transactionRepository.findByIdWithDetails(50L)).thenReturn(Optional.of(pendingDeposit));
        when(platformProfileRepository.findFirstWithOwner()).thenReturn(Optional.of(
                PlatformProfile.builder().owner(owner).build()));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        TransactionResponse res = businessService.confirmDeposit(50L);

        assertEquals(TransactionStatus.COMPLETED, res.status());
        assertEquals(new BigDecimal("0.00"), res.platformFee());
        assertEquals(new BigDecimal("400000.00"), aliceWallet.getBalance());
        assertEquals("owner", res.reviewedBy());
        assertNotNull(res.reviewedAt());
    }

    @Test
    void declineDeposit_shouldNotChangeBalanceAndSaveReason() {
        Transaction pendingDeposit = Transaction.builder()
                .id(51L)
                .referenceCode("DEP-20261217-654321")
                .receiverWallet(bobWallet)
                .attributedUser(bob)
                .amount(new BigDecimal("200000.00"))
                .platformFee(new BigDecimal("0.00"))
                .type(TransactionType.DEPOSIT)
                .status(TransactionStatus.PENDING)
                .paymentMethod("WavePay")
                .externalTxLast6("654321")
                .receiptImagePath("slip2.png")
                .build();

        when(transactionRepository.findByIdWithDetails(51L)).thenReturn(Optional.of(pendingDeposit));
        when(platformProfileRepository.findFirstWithOwner()).thenReturn(Optional.of(
                PlatformProfile.builder().owner(owner).build()));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        TransactionResponse res = businessService.declineDeposit(51L, "Transaction ID mismatch");

        assertEquals(TransactionStatus.DECLINED, res.status());
        assertEquals("Transaction ID mismatch", res.declineReason());
        assertEquals(new BigDecimal("50000.00"), bobWallet.getBalance());
        verify(walletRepository, never()).save(any());
    }

    @Test
    void getProfitByUser_shouldSupportSortingByProfitAndTransactionCount() {
        LocalDateTime now = LocalDateTime.now();
        Transaction aliceTx = Transaction.builder()
                .id(1L).referenceCode("T1").senderWallet(aliceWallet).receiverWallet(bobWallet)
                .attributedUser(alice).amount(new BigDecimal("500000.00")).platformFee(new BigDecimal("2500.00"))
                .type(TransactionType.TRANSFER).status(TransactionStatus.COMPLETED).createdAt(now.minusDays(2)).build();
        Transaction bobTx1 = Transaction.builder()
                .id(2L).referenceCode("T2").senderWallet(bobWallet).receiverWallet(aliceWallet)
                .attributedUser(bob).amount(new BigDecimal("100000.00")).platformFee(new BigDecimal("500.00"))
                .type(TransactionType.TRANSFER).status(TransactionStatus.COMPLETED).createdAt(now.minusDays(1)).build();
        Transaction bobTx2 = Transaction.builder()
                .id(3L).referenceCode("T3").senderWallet(bobWallet).receiverWallet(aliceWallet)
                .attributedUser(bob).amount(new BigDecimal("100000.00")).platformFee(new BigDecimal("500.00"))
                .type(TransactionType.TRANSFER).status(TransactionStatus.COMPLETED).createdAt(now).build();

        when(userRepository.findByRole(Role.ROLE_USER)).thenReturn(List.of(alice, bob));
        when(walletRepository.findAllWithUsers()).thenReturn(List.of(aliceWallet, bobWallet));
        when(transactionRepository.findAllWithDetailsDesc()).thenReturn(List.of(bobTx2, bobTx1, aliceTx));

        List<UserProfitSummaryResponse> byProfitDesc = businessService.getProfitByUser("profit", "desc", null);
        assertEquals("alice", byProfitDesc.get(0).username());
        assertEquals(new BigDecimal("2500.00"), byProfitDesc.get(0).totalProfit());

        List<UserProfitSummaryResponse> byCountDesc = businessService.getProfitByUser("transactionCount", "desc", null);
        assertEquals("bob", byCountDesc.get(0).username());
        assertEquals(2L, byCountDesc.get(0).transactionCount());
    }
}
