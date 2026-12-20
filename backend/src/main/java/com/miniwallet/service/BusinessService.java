package com.miniwallet.service;

import com.miniwallet.dto.BusinessDtos.BusinessOverviewResponse;
import com.miniwallet.dto.BusinessDtos.UserProfitSummaryResponse;
import com.miniwallet.dto.WalletDtos.TransactionResponse;
import com.miniwallet.entity.PlatformProfile;
import com.miniwallet.entity.Transaction;
import com.miniwallet.entity.User;
import com.miniwallet.entity.Wallet;
import com.miniwallet.entity.enums.*;
import com.miniwallet.exception.BadRequestException;
import com.miniwallet.exception.ForbiddenActionException;
import com.miniwallet.exception.ResourceNotFoundException;
import com.miniwallet.repository.PlatformProfileRepository;
import com.miniwallet.repository.TransactionRepository;
import com.miniwallet.repository.UserRepository;
import com.miniwallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BusinessService {

    private final PlatformProfileRepository platformProfileRepository;
    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final DtoMapper dtoMapper;

    @Transactional(readOnly = true)
    public BusinessOverviewResponse getOverview() {
        // TODO: SECURITY - Restrict to ROLE_BUSINESS (Platform Owner)
        PlatformProfile profile = platformProfileRepository.findFirstWithOwner()
                .orElseThrow(() -> new ResourceNotFoundException("Platform profile not initialized"));

        Wallet ownerWallet = walletRepository.findByIsPlatformWalletTrue()
                .orElseThrow(() -> new ResourceNotFoundException("Platform revenue wallet not found"));

        List<Transaction> allTxs = transactionRepository.findAllWithDetailsDesc();

        BigDecimal totalProfit = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalVolume = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        long completedOrFlaggedCount = 0;
        long pendingDepositCount = 0;
        long flaggedCount = 0;

        for (Transaction tx : allTxs) {
            if (tx.getStatus() == TransactionStatus.COMPLETED || tx.getStatus() == TransactionStatus.FLAGGED) {
                totalProfit = totalProfit.add(tx.getPlatformFee());
                totalVolume = totalVolume.add(tx.getAmount());
                completedOrFlaggedCount++;
            }
            if (tx.getType() == TransactionType.DEPOSIT && tx.getStatus() == TransactionStatus.PENDING) {
                pendingDepositCount++;
            }
            if (tx.getStatus() == TransactionStatus.FLAGGED) {
                flaggedCount++;
            }
        }

        return new BusinessOverviewResponse(
                profile.getPlatformName(),
                profile.getTaxId(),
                profile.getFeeRate(),
                ownerWallet.getCurrency(),
                profile.getOwner().getUsername(),
                ownerWallet.getWalletNumber(),
                ownerWallet.getBalance(),
                totalProfit,
                totalVolume,
                completedOrFlaggedCount,
                pendingDepositCount,
                flaggedCount
        );
    }

    @Transactional(readOnly = true)
    public List<UserProfitSummaryResponse> getProfitByUser(String sortBy, String sortDir, String search) {
        // TODO: SECURITY - Restrict to ROLE_BUSINESS (Platform Owner)
        List<User> standardUsers = userRepository.findByRole(Role.ROLE_USER);
        Map<Long, Wallet> walletsByUserId = walletRepository.findAllWithUsers().stream()
                .collect(Collectors.toMap(w -> w.getUser().getId(), Function.identity()));

        List<Transaction> settledTxs = transactionRepository.findAllWithDetailsDesc().stream()
                .filter(tx -> tx.getStatus() == TransactionStatus.COMPLETED || tx.getStatus() == TransactionStatus.FLAGGED)
                .toList();

        Map<Long, List<Transaction>> txsByAttributedUser = settledTxs.stream()
                .collect(Collectors.groupingBy(tx -> tx.getAttributedUser().getId()));

        String normalizedSearch = search != null ? search.trim().toLowerCase(Locale.ROOT) : "";

        List<UserProfitSummaryResponse> summaries = new ArrayList<>();
        for (User user : standardUsers) {
            if (!normalizedSearch.isEmpty()) {
                boolean matches = user.getUsername().toLowerCase(Locale.ROOT).contains(normalizedSearch)
                        || user.getFullName().toLowerCase(Locale.ROOT).contains(normalizedSearch);
                if (!matches) {
                    continue;
                }
            }

            Wallet wallet = walletsByUserId.get(user.getId());
            List<Transaction> userTxs = txsByAttributedUser.getOrDefault(user.getId(), List.of());

            long txCount = userTxs.size();
            BigDecimal totalVolume = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            BigDecimal totalProfit = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            LocalDateTime lastTxAt = null;

            for (Transaction tx : userTxs) {
                totalVolume = totalVolume.add(tx.getAmount());
                totalProfit = totalProfit.add(tx.getPlatformFee());
                if (lastTxAt == null || tx.getCreatedAt().isAfter(lastTxAt)) {
                    lastTxAt = tx.getCreatedAt();
                }
            }

            BigDecimal avgFee = txCount > 0
                    ? totalProfit.divide(BigDecimal.valueOf(txCount), 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

            summaries.add(new UserProfitSummaryResponse(
                    user.getId(),
                    user.getUsername(),
                    user.getFullName(),
                    wallet != null ? wallet.getWalletNumber() : "N/A",
                    wallet != null ? wallet.getStatus() : null,
                    user.getAccountStatus(),
                    txCount,
                    totalVolume,
                    totalProfit,
                    avgFee,
                    lastTxAt
            ));
        }

        boolean asc = "asc".equalsIgnoreCase(sortDir);
        String sortKey = sortBy != null ? sortBy.trim() : "profit";

        Comparator<UserProfitSummaryResponse> comparator = switch (sortKey) {
            case "volume" -> Comparator.comparing(UserProfitSummaryResponse::totalVolume);
            case "transactionCount" -> Comparator.comparingLong(UserProfitSummaryResponse::transactionCount);
            case "username" -> Comparator.comparing(UserProfitSummaryResponse::username, String.CASE_INSENSITIVE_ORDER);
            case "lastActivity" -> Comparator.comparing(
                    UserProfitSummaryResponse::lastTransactionAt,
                    Comparator.nullsFirst(LocalDateTime::compareTo)
            );
            default -> Comparator.comparing(UserProfitSummaryResponse::totalProfit);
        };

        if (!asc) {
            comparator = comparator.reversed();
        }
        // Always tie-break by username ascending for deterministic ordering
        comparator = comparator.thenComparing(UserProfitSummaryResponse::username, String.CASE_INSENSITIVE_ORDER);

        summaries.sort(comparator);
        return summaries;
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getAllTransactions(
            String status,
            String type,
            Long userId,
            String search,
            LocalDate startDate,
            LocalDate endDate,
            String sortBy,
            String sortDir
    ) {
        // TODO: SECURITY - Restrict to ROLE_BUSINESS (Platform Owner)
        TransactionStatus statusFilter = parseEnumOrNull(status, TransactionStatus.class);
        TransactionType typeFilter = parseEnumOrNull(type, TransactionType.class);
        String q = search != null ? search.trim().toLowerCase(Locale.ROOT) : "";

        List<Transaction> filtered = transactionRepository.findAllWithDetailsDesc().stream()
                .filter(tx -> statusFilter == null || tx.getStatus() == statusFilter)
                .filter(tx -> typeFilter == null || tx.getType() == typeFilter)
                .filter(tx -> userId == null || tx.getAttributedUser().getId().equals(userId))
                .filter(tx -> startDate == null || !tx.getCreatedAt().toLocalDate().isBefore(startDate))
                .filter(tx -> endDate == null || !tx.getCreatedAt().toLocalDate().isAfter(endDate))
                .filter(tx -> q.isEmpty() || matchesSearch(tx, q))
                .toList();

        boolean asc = "asc".equalsIgnoreCase(sortDir);
        String sortKey = sortBy != null ? sortBy.trim() : "createdAt";

        Comparator<Transaction> comparator = switch (sortKey) {
            case "amount" -> Comparator.comparing(Transaction::getAmount);
            case "platformFee" -> Comparator.comparing(Transaction::getPlatformFee);
            default -> Comparator.comparing(Transaction::getCreatedAt).thenComparing(Transaction::getId);
        };

        if (!asc) {
            comparator = comparator.reversed();
        }

        return filtered.stream()
                .sorted(comparator)
                .map(dtoMapper::toTransactionResponse)
                .toList();
    }

    @Transactional
    public TransactionResponse toggleTransactionFlag(Long transactionId) {
        // TODO: SECURITY - Restrict to ROLE_BUSINESS or ROLE_SEC_ADMIN & audit flag event
        Transaction tx = transactionRepository.findByIdWithDetails(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found: " + transactionId));

        if (tx.getStatus() == TransactionStatus.COMPLETED) {
            tx.setStatus(TransactionStatus.FLAGGED);
        } else if (tx.getStatus() == TransactionStatus.FLAGGED) {
            tx.setStatus(TransactionStatus.COMPLETED);
        } else {
            throw new BadRequestException("Only COMPLETED or FLAGGED transactions can be flagged/unflagged");
        }

        Transaction saved = transactionRepository.save(tx);
        return dtoMapper.toTransactionResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getDeposits(String status, String search) {
        // TODO: SECURITY - Restrict to ROLE_BUSINESS (Platform Owner)
        TransactionStatus statusFilter = parseEnumOrNull(status, TransactionStatus.class);
        String q = search != null ? search.trim().toLowerCase(Locale.ROOT) : "";

        return transactionRepository.findByTypeWithDetailsDesc(TransactionType.DEPOSIT).stream()
                .filter(tx -> statusFilter == null || tx.getStatus() == statusFilter)
                .filter(tx -> q.isEmpty() || matchesSearch(tx, q))
                .map(dtoMapper::toTransactionResponse)
                .toList();
    }

    @Transactional
    public TransactionResponse confirmDeposit(Long transactionId) {
        // TODO: SECURITY - Enforce ROLE_BUSINESS principal & audit approval action
        Transaction tx = transactionRepository.findByIdWithDetails(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Deposit transaction not found: " + transactionId));

        if (tx.getType() != TransactionType.DEPOSIT) {
            throw new BadRequestException("Transaction is not a deposit request");
        }
        if (tx.getStatus() != TransactionStatus.PENDING) {
            throw new BadRequestException("Only PENDING deposit requests can be confirmed (current status: " + tx.getStatus() + ")");
        }

        Wallet targetWallet = tx.getReceiverWallet();
        if (targetWallet.getStatus() != WalletStatus.ACTIVE) {
            throw new ForbiddenActionException("Cannot confirm deposit: recipient wallet " + targetWallet.getWalletNumber() + " is FROZEN");
        }

        String ownerUsername = platformProfileRepository.findFirstWithOwner()
                .map(p -> p.getOwner().getUsername())
                .orElse("owner");

        // Deposits carry 0.00 fee ("not deposit fees") -> full principal credited upon owner confirmation
        targetWallet.setBalance(targetWallet.getBalance().add(tx.getAmount()));
        walletRepository.save(targetWallet);

        tx.setPlatformFee(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        tx.setStatus(TransactionStatus.COMPLETED);
        tx.setDeclineReason(null);
        tx.setReviewedBy(ownerUsername);
        tx.setReviewedAt(LocalDateTime.now());

        Transaction saved = transactionRepository.save(tx);
        return dtoMapper.toTransactionResponse(saved);
    }

    @Transactional
    public TransactionResponse declineDeposit(Long transactionId, String reason) {
        // TODO: SECURITY - Enforce ROLE_BUSINESS principal & audit decline action
        if (reason == null || reason.isBlank()) {
            throw new BadRequestException("Decline reason is required");
        }

        Transaction tx = transactionRepository.findByIdWithDetails(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Deposit transaction not found: " + transactionId));

        if (tx.getType() != TransactionType.DEPOSIT) {
            throw new BadRequestException("Transaction is not a deposit request");
        }
        if (tx.getStatus() != TransactionStatus.PENDING) {
            throw new BadRequestException("Only PENDING deposit requests can be declined (current status: " + tx.getStatus() + ")");
        }

        String ownerUsername = platformProfileRepository.findFirstWithOwner()
                .map(p -> p.getOwner().getUsername())
                .orElse("owner");

        tx.setStatus(TransactionStatus.DECLINED);
        tx.setDeclineReason(reason.trim());
        tx.setReviewedBy(ownerUsername);
        tx.setReviewedAt(LocalDateTime.now());

        Transaction saved = transactionRepository.save(tx);
        return dtoMapper.toTransactionResponse(saved);
    }

    private boolean matchesSearch(Transaction tx, String q) {
        if (tx.getReferenceCode().toLowerCase(Locale.ROOT).contains(q)) return true;
        if (tx.getDescription() != null && tx.getDescription().toLowerCase(Locale.ROOT).contains(q)) return true;
        if (tx.getAttributedUser().getUsername().toLowerCase(Locale.ROOT).contains(q)) return true;
        if (tx.getAttributedUser().getFullName().toLowerCase(Locale.ROOT).contains(q)) return true;
        if (tx.getReceiverWallet().getWalletNumber().toLowerCase(Locale.ROOT).contains(q)) return true;
        if (tx.getSenderWallet() != null && tx.getSenderWallet().getWalletNumber().toLowerCase(Locale.ROOT).contains(q)) return true;
        if (tx.getPaymentMethod() != null && tx.getPaymentMethod().toLowerCase(Locale.ROOT).contains(q)) return true;
        return tx.getExternalTxLast6() != null && tx.getExternalTxLast6().toLowerCase(Locale.ROOT).contains(q);
    }

    private <E extends Enum<E>> E parseEnumOrNull(String value, Class<E> enumType) {
        if (value == null || value.isBlank() || "ALL".equalsIgnoreCase(value.trim())) {
            return null;
        }
        try {
            return Enum.valueOf(enumType, value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid " + enumType.getSimpleName() + " value: " + value);
        }
    }
}
