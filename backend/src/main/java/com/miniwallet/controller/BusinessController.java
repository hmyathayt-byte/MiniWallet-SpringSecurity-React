package com.miniwallet.controller;

import com.miniwallet.dto.BusinessDtos.BusinessOverviewResponse;
import com.miniwallet.dto.BusinessDtos.DeclineDepositRequest;
import com.miniwallet.dto.BusinessDtos.UserProfitSummaryResponse;
import com.miniwallet.dto.WalletDtos.TransactionResponse;
import com.miniwallet.service.BusinessService;
import com.miniwallet.service.WalletService;
import com.miniwallet.service.WalletService.ReceiptResourceData;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

// TODO: SECURITY - Map /api/business/** to a SecurityFilterChain requiring ROLE_BUSINESS (Platform Owner)
@RestController
@RequestMapping("/api/business")
@RequiredArgsConstructor
public class BusinessController {

    private final BusinessService businessService;
    private final WalletService walletService;

    @GetMapping("/overview")
    public ResponseEntity<BusinessOverviewResponse> getOverview() {
        return ResponseEntity.ok(businessService.getOverview());
    }

    @GetMapping("/profit-by-user")
    public ResponseEntity<List<UserProfitSummaryResponse>> getProfitByUser(
            @RequestParam(defaultValue = "profit") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @RequestParam(required = false) String search
    ) {
        return ResponseEntity.ok(businessService.getProfitByUser(sortBy, sortDir, search));
    }

    @GetMapping("/transactions")
    public ResponseEntity<List<TransactionResponse>> getAllTransactions(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        return ResponseEntity.ok(businessService.getAllTransactions(
                status, type, userId, search, startDate, endDate, sortBy, sortDir));
    }

    @PatchMapping("/transactions/{transactionId}/flag")
    public ResponseEntity<TransactionResponse> toggleTransactionFlag(@PathVariable Long transactionId) {
        return ResponseEntity.ok(businessService.toggleTransactionFlag(transactionId));
    }

    @GetMapping("/deposits")
    public ResponseEntity<List<TransactionResponse>> getDeposits(
            @RequestParam(required = false, defaultValue = "PENDING") String status,
            @RequestParam(required = false) String search
    ) {
        return ResponseEntity.ok(businessService.getDeposits(status, search));
    }

    @GetMapping("/deposits/{transactionId}/receipt")
    public ResponseEntity<Resource> getDepositReceipt(@PathVariable Long transactionId) {
        ReceiptResourceData data = walletService.getTransactionReceipt(transactionId);
        return ResponseEntity.ok()
                .contentType(data.mediaType())
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + data.filename() + "\"")
                .body(data.resource());
    }

    @PatchMapping("/deposits/{transactionId}/confirm")
    public ResponseEntity<TransactionResponse> confirmDeposit(@PathVariable Long transactionId) {
        return ResponseEntity.ok(businessService.confirmDeposit(transactionId));
    }

    @PatchMapping("/deposits/{transactionId}/decline")
    public ResponseEntity<TransactionResponse> declineDeposit(
            @PathVariable Long transactionId,
            @Valid @RequestBody DeclineDepositRequest request
    ) {
        return ResponseEntity.ok(businessService.declineDeposit(transactionId, request.reason()));
    }
}
