package com.miniwallet.service;

import com.miniwallet.dto.SecurityDtos.*;
import com.miniwallet.entity.SecurityEvent;
import com.miniwallet.entity.User;
import com.miniwallet.entity.Wallet;
import com.miniwallet.entity.enums.AccountStatus;
import com.miniwallet.entity.enums.Severity;
import com.miniwallet.entity.enums.WalletStatus;
import com.miniwallet.exception.BadRequestException;
import com.miniwallet.exception.ResourceNotFoundException;
import com.miniwallet.repository.SecurityEventRepository;
import com.miniwallet.repository.UserRepository;
import com.miniwallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SecurityAdminService {

    private final SecurityEventRepository securityEventRepository;
    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final DtoMapper dtoMapper;

    @Transactional(readOnly = true)
    public SecurityOverviewResponse getOverview() {
        // TODO: SECURITY - Restrict to ROLE_SEC_ADMIN
        long totalAlerts = securityEventRepository.count();
        long criticalAlerts = securityEventRepository.countBySeverity(Severity.CRITICAL);
        long highAlerts = securityEventRepository.countBySeverity(Severity.HIGH);
        long lockedOrBanned = userRepository.countByAccountStatusIn(
                List.of(AccountStatus.LOCKED, AccountStatus.BANNED));
        long frozenWallets = walletRepository.countByStatus(WalletStatus.FROZEN);

        return new SecurityOverviewResponse(
                totalAlerts,
                criticalAlerts,
                highAlerts,
                lockedOrBanned,
                frozenWallets
        );
    }

    @Transactional(readOnly = true)
    public List<SecurityEventResponse> getEvents(String severity, String eventType) {
        // TODO: SECURITY - Restrict to ROLE_SEC_ADMIN and stream live events via SSE/WebSocket
        Severity sevFilter = null;
        if (severity != null && !severity.isBlank() && !"ALL".equalsIgnoreCase(severity.trim())) {
            try {
                sevFilter = Severity.valueOf(severity.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                throw new BadRequestException("Invalid severity filter: " + severity);
            }
        }
        String typeFilter = eventType != null ? eventType.trim().toLowerCase(Locale.ROOT) : "";

        Severity finalSevFilter = sevFilter;
        return securityEventRepository.findAllByOrderByCreatedAtDescIdDesc().stream()
                .filter(ev -> finalSevFilter == null || ev.getSeverity() == finalSevFilter)
                .filter(ev -> typeFilter.isEmpty() || "all".equals(typeFilter)
                        || ev.getEventType().toLowerCase(Locale.ROOT).contains(typeFilter))
                .map(dtoMapper::toSecurityEventResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SecurityEventResponse> getEventsForExport(String severity, LocalDate startDate, LocalDate endDate) {
        return getEvents(severity, null).stream()
                .filter(ev -> startDate == null || !ev.createdAt().toLocalDate().isBefore(startDate))
                .filter(ev -> endDate == null || !ev.createdAt().toLocalDate().isAfter(endDate))
                .toList();
    }

    @Transactional
    public SecurityEventResponse simulateEvent(SimulateSecurityEventRequest request) {
        // TODO: SECURITY - Replace simulation endpoint with automated Spring Security Authentication/Authorization event listeners
        String eventType = (request != null && request.eventType() != null && !request.eventType().isBlank())
                ? request.eventType().trim().toUpperCase(Locale.ROOT)
                : "IDOR_ATTEMPT";
        Severity severity = (request != null && request.severity() != null)
                ? request.severity()
                : Severity.HIGH;
        String username = (request != null && request.username() != null && !request.username().isBlank())
                ? request.username().trim()
                : "bob";
        String ipAddress = (request != null && request.ipAddress() != null && !request.ipAddress().isBlank())
                ? request.ipAddress().trim()
                : "203.81.74.19";
        String endpoint = (request != null && request.endpoint() != null && !request.endpoint().isBlank())
                ? request.endpoint().trim()
                : "/api/wallet/user/2";
        String details = (request != null && request.details() != null && !request.details().isBlank())
                ? request.details().trim()
                : "Simulated security probe detected during pre-hardening verification";

        SecurityEvent event = SecurityEvent.builder()
                .eventType(eventType)
                .severity(severity)
                .username(username)
                .ipAddress(ipAddress)
                .endpoint(endpoint)
                .details(details)
                .build();

        return dtoMapper.toSecurityEventResponse(securityEventRepository.save(event));
    }

    @Transactional(readOnly = true)
    public List<AdminUserWalletResponse> getAllUsersWithWallets() {
        // TODO: SECURITY - Restrict to ROLE_SEC_ADMIN
        List<User> users = userRepository.findAllByOrderByIdAsc();
        Map<Long, Wallet> walletsByUserId = walletRepository.findAllWithUsers().stream()
                .collect(Collectors.toMap(w -> w.getUser().getId(), Function.identity()));

        return users.stream()
                .map(u -> dtoMapper.toAdminUserWalletResponse(u, walletsByUserId.get(u.getId())))
                .toList();
    }

    @Transactional
    public AdminUserWalletResponse updateUserAccountStatus(Long userId, AccountStatus status) {
        // TODO: SECURITY - Restrict to ROLE_SEC_ADMIN, revoke active JWTs when locking/banning, and log audit trail
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

        user.setAccountStatus(status);
        if (status == AccountStatus.ACTIVE) {
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
        }
        User saved = userRepository.save(user);
        Wallet wallet = walletRepository.findByUserIdWithUser(userId).orElse(null);
        return dtoMapper.toAdminUserWalletResponse(saved, wallet);
    }

    @Transactional
    public AdminUserWalletResponse updateWalletStatus(Long walletId, WalletStatus status) {
        // TODO: SECURITY - Restrict to ROLE_SEC_ADMIN and record containment SecurityEvent
        Wallet wallet = walletRepository.findByIdWithUser(walletId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found: " + walletId));

        if (wallet.isPlatformWallet() && status == WalletStatus.FROZEN) {
            throw new BadRequestException("The Platform Owner revenue wallet cannot be frozen");
        }

        wallet.setStatus(status);
        Wallet savedWallet = walletRepository.save(wallet);
        return dtoMapper.toAdminUserWalletResponse(savedWallet.getUser(), savedWallet);
    }
}
