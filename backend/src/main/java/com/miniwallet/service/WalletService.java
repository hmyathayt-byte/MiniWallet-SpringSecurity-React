package com.miniwallet.service;

import com.miniwallet.dto.WalletDtos.TransactionResponse;
import com.miniwallet.dto.WalletDtos.TransferRequest;
import com.miniwallet.dto.WalletDtos.WalletResponse;
import com.miniwallet.entity.PlatformProfile;
import com.miniwallet.entity.Transaction;
import com.miniwallet.entity.Wallet;
import com.miniwallet.entity.enums.*;
import com.miniwallet.exception.BadRequestException;
import com.miniwallet.exception.ConflictException;
import com.miniwallet.exception.ForbiddenActionException;
import com.miniwallet.exception.ResourceNotFoundException;
import com.miniwallet.repository.PlatformProfileRepository;
import com.miniwallet.repository.TransactionRepository;
import com.miniwallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WalletService {

    private static final BigDecimal DEFAULT_FEE_RATE = new BigDecimal("0.0050");
    private static final String SUPPORTED_CURRENCY = "MMK";

    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;
    private final PlatformProfileRepository platformProfileRepository;
    private final FileStorageService fileStorageService;
    private final DtoMapper dtoMapper;

    @Transactional(readOnly = true)
    public WalletResponse getWalletByUserId(Long userId) {
        // TODO: SECURITY - Enforce @PreAuthorize ownership check (#userId == principal.id) to prevent IDOR
        Wallet wallet = walletRepository.findByUserIdWithUser(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found for user ID: " + userId));
        return dtoMapper.toWalletResponse(wallet);
    }

    @Transactional(readOnly = true)
    public WalletResponse getWalletById(Long walletId) {
        // TODO: SECURITY - Enforce @PreAuthorize ownership check to prevent IDOR
        Wallet wallet = walletRepository.findByIdWithUser(walletId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found with ID: " + walletId));
        return dtoMapper.toWalletResponse(wallet);
    }

    /**
     * Local payment deposit submission in MMK.
     * - No deposit fees (platformFee = 0.00).
     * - Requires last 6 digits of local payment transaction ID and transaction receipt photo.
     * - Remains PENDING until the Platform Owner confirms or declines it.
     */
    @Transactional
    public TransactionResponse submitLocalDeposit(
            Long walletId,
            BigDecimal rawAmount,
            String paymentMethod,
            String last6Digits,
            String description,
            MultipartFile receiptFile
    ) {
        // TODO: SECURITY - Verify authenticated user owns walletId and enforce upload rate limiting
        if (walletId == null) {
            throw new BadRequestException("Wallet ID is required");
        }
        if (rawAmount == null || rawAmount.compareTo(new BigDecimal("100.00")) < 0) {
            throw new BadRequestException("Minimum local deposit amount is 100.00 MMK");
        }
        if (paymentMethod == null || paymentMethod.isBlank()) {
            throw new BadRequestException("Local payment method is required (e.g., KBZPay, WavePay)");
        }
        if (last6Digits == null || !last6Digits.trim().matches("^\\d{6}$")) {
            throw new BadRequestException("Please enter the exact last 6 digits of the local transaction ID");
        }

        Wallet targetWallet = walletRepository.findByIdWithUser(walletId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found with ID: " + walletId));

        if (!SUPPORTED_CURRENCY.equalsIgnoreCase(targetWallet.getCurrency())) {
            throw new BadRequestException("Only MMK currency is supported");
        }
        if (targetWallet.isPlatformWallet()) {
            throw new BadRequestException("Platform revenue wallet cannot accept manual deposits");
        }
        if (targetWallet.getUser().getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ForbiddenActionException("Account is " + targetWallet.getUser().getAccountStatus() + ". Deposits are disabled.");
        }
        if (targetWallet.getStatus() != WalletStatus.ACTIVE) {
            throw new ForbiddenActionException("Wallet is FROZEN. Deposits cannot be submitted.");
        }

        String storedReceiptFilename = fileStorageService.storeReceiptImage(receiptFile);
        BigDecimal amount = rawAmount.setScale(2, RoundingMode.HALF_UP);
        String cleanNote = (description != null && !description.isBlank())
                ? description.trim()
                : paymentMethod.trim() + " local deposit (ref ••••" + last6Digits.trim() + ")";

        Transaction depositTx = Transaction.builder()
                .referenceCode(generateReferenceCode("DEP"))
                .senderWallet(null)
                .receiverWallet(targetWallet)
                .attributedUser(targetWallet.getUser())
                .amount(amount)
                .platformFee(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .type(TransactionType.DEPOSIT)
                .status(TransactionStatus.PENDING)
                .description(cleanNote)
                .paymentMethod(paymentMethod.trim())
                .externalTxLast6(last6Digits.trim())
                .receiptImagePath(storedReceiptFilename)
                .build();

        Transaction saved = transactionRepository.save(depositTx);
        return dtoMapper.toTransactionResponse(saved);
    }

    /**
     * Wallet-to-wallet MMK transfer with automatic 0.5% platform fee credited to Platform Owner.
     */
    @Transactional
    public TransactionResponse transfer(TransferRequest request) {
        // TODO: SECURITY - Enforce X-Idempotency-Key replay guard and Step-Up MFA (PIN/OTP) for transfers > 500,000 MMK
        if (request.idempotencyKey() != null && !request.idempotencyKey().isBlank()) {
            String key = request.idempotencyKey().trim();
            if (transactionRepository.findByIdempotencyKey(key).isPresent()) {
                throw new ConflictException("Duplicate idempotency key detected: " + key);
            }
        }

        Wallet senderWallet = walletRepository.findByIdWithUser(request.senderWalletId())
                .orElseThrow(() -> new ResourceNotFoundException("Sender wallet not found"));

        Wallet receiverWallet = walletRepository.findByWalletNumberWithUser(request.recipientWalletNumber().trim())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Recipient wallet not found: " + request.recipientWalletNumber()));

        if (senderWallet.getId().equals(receiverWallet.getId())) {
            throw new BadRequestException("Cannot transfer to your own wallet");
        }
        if (receiverWallet.isPlatformWallet()) {
            throw new BadRequestException("Direct transfers to the Platform Owner revenue wallet are not permitted");
        }
        if (!SUPPORTED_CURRENCY.equalsIgnoreCase(senderWallet.getCurrency())
                || !SUPPORTED_CURRENCY.equalsIgnoreCase(receiverWallet.getCurrency())) {
            throw new BadRequestException("All wallet transfers must use MMK currency");
        }

        if (senderWallet.getUser().getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ForbiddenActionException("Sender account is " + senderWallet.getUser().getAccountStatus());
        }
        if (senderWallet.getStatus() != WalletStatus.ACTIVE) {
            throw new ForbiddenActionException("Sender wallet is FROZEN and cannot send funds");
        }
        if (receiverWallet.getStatus() != WalletStatus.ACTIVE) {
            throw new ForbiddenActionException("Recipient wallet is FROZEN and cannot receive funds");
        }

        Wallet platformWallet = walletRepository.findByIsPlatformWalletTrue()
                .orElseThrow(() -> new IllegalStateException("Platform Owner revenue wallet is missing"));

        BigDecimal feeRate = platformProfileRepository.findFirstWithOwner()
                .map(PlatformProfile::getFeeRate)
                .orElse(DEFAULT_FEE_RATE);

        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_UP);
        BigDecimal fee = amount.multiply(feeRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalDebit = amount.add(fee);

        if (senderWallet.getBalance().compareTo(totalDebit) < 0) {
            throw new BadRequestException(String.format(
                    "Insufficient balance. Required: %,.2f MMK (Principal %,.2f + 0.5%% Fee %,.2f), Available: %,.2f MMK",
                    totalDebit, amount, fee, senderWallet.getBalance()));
        }

        senderWallet.setBalance(senderWallet.getBalance().subtract(totalDebit));
        receiverWallet.setBalance(receiverWallet.getBalance().add(amount));
        platformWallet.setBalance(platformWallet.getBalance().add(fee));

        walletRepository.save(senderWallet);
        walletRepository.save(receiverWallet);
        walletRepository.save(platformWallet);

        String desc = (request.description() != null && !request.description().isBlank())
                ? request.description().trim()
                : "Transfer to " + receiverWallet.getWalletNumber();

        Transaction tx = Transaction.builder()
                .referenceCode(generateReferenceCode("TRF"))
                .idempotencyKey(request.idempotencyKey() != null && !request.idempotencyKey().isBlank()
                        ? request.idempotencyKey().trim()
                        : null)
                .senderWallet(senderWallet)
                .receiverWallet(receiverWallet)
                .attributedUser(senderWallet.getUser())
                .amount(amount)
                .platformFee(fee)
                .type(TransactionType.TRANSFER)
                .status(TransactionStatus.COMPLETED)
                .description(desc)
                .build();

        Transaction saved = transactionRepository.save(tx);
        return dtoMapper.toTransactionResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getWalletTransactions(Long walletId) {
        // TODO: SECURITY - Verify caller owns walletId before returning transaction history
        if (!walletRepository.existsById(walletId)) {
            throw new ResourceNotFoundException("Wallet not found with ID: " + walletId);
        }
        return transactionRepository.findAllForWallet(walletId).stream()
                .map(dtoMapper::toTransactionResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ReceiptResourceData getTransactionReceipt(Long transactionId) {
        // TODO: SECURITY - Enforce ownership or ROLE_BUSINESS check before streaming receipt photos
        Transaction tx = transactionRepository.findByIdWithDetails(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found: " + transactionId));
        Resource resource = fileStorageService.loadReceiptAsResource(tx.getReceiptImagePath());
        MediaType mediaType = fileStorageService.resolveMediaType(tx.getReceiptImagePath());
        return new ReceiptResourceData(resource, mediaType, tx.getReceiptImagePath());
    }

    public record ReceiptResourceData(Resource resource, MediaType mediaType, String filename) {
    }

    private String generateReferenceCode(String prefix) {
        String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String randomPart = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return prefix + "-" + datePart + "-" + randomPart;
    }
}
