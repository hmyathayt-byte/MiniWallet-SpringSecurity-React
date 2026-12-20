package com.miniwallet.controller;

import com.miniwallet.dto.SecurityDtos.*;
import com.miniwallet.service.SecurityAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// TODO: SECURITY - Map /api/admin/security/** to a strict SecurityFilterChain requiring ROLE_SEC_ADMIN + mTLS/IP allowlist
@RestController
@RequestMapping("/api/admin/security")
@RequiredArgsConstructor
public class SecurityAdminController {

    private final SecurityAdminService securityAdminService;

    @GetMapping("/overview")
    public ResponseEntity<SecurityOverviewResponse> getOverview() {
        return ResponseEntity.ok(securityAdminService.getOverview());
    }

    @GetMapping("/events")
    public ResponseEntity<List<SecurityEventResponse>> getEvents(
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String eventType
    ) {
        // TODO: SECURITY - Upgrade to SSE (SseEmitter) or WebSocket stream for real-time SIEM alerts
        return ResponseEntity.ok(securityAdminService.getEvents(severity, eventType));
    }

    @PostMapping("/events/simulate")
    public ResponseEntity<SecurityEventResponse> simulateEvent(
            @RequestBody(required = false) SimulateSecurityEventRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(securityAdminService.simulateEvent(request));
    }

    @GetMapping("/users")
    public ResponseEntity<List<AdminUserWalletResponse>> getAllUsers() {
        return ResponseEntity.ok(securityAdminService.getAllUsersWithWallets());
    }

    @PatchMapping("/users/{userId}/status")
    public ResponseEntity<AdminUserWalletResponse> updateAccountStatus(
            @PathVariable Long userId,
            @Valid @RequestBody UpdateAccountStatusRequest request
    ) {
        return ResponseEntity.ok(securityAdminService.updateUserAccountStatus(userId, request.status()));
    }

    @PatchMapping("/wallets/{walletId}/status")
    public ResponseEntity<AdminUserWalletResponse> updateWalletStatus(
            @PathVariable Long walletId,
            @Valid @RequestBody UpdateWalletStatusRequest request
    ) {
        return ResponseEntity.ok(securityAdminService.updateWalletStatus(walletId, request.status()));
    }
}
