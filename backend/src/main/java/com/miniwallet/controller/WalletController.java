package com.miniwallet.controller;

import com.miniwallet.dto.WalletDtos.TransactionResponse;
import com.miniwallet.dto.WalletDtos.TransferRequest;
import com.miniwallet.dto.WalletDtos.WalletResponse;
import com.miniwallet.service.WalletService;
import com.miniwallet.service.WalletService.ReceiptResourceData;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

// TODO: SECURITY - Map /api/wallet/** to a stateful/JWT SecurityFilterChain requiring ROLE_USER
@RestController
@RequestMapping("/api/wallet")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;

    @GetMapping("/user/{userId}")
    public ResponseEntity<WalletResponse> getWalletByUserId(@PathVariable Long userId) {
        // TODO: SECURITY - Add @PreAuthorize ownership check (#userId == authentication.principal.id) to prevent IDOR
        return ResponseEntity.ok(walletService.getWalletByUserId(userId));
    }

    @GetMapping("/{walletId}")
    public ResponseEntity<WalletResponse> getWalletById(@PathVariable Long walletId) {
        // TODO: SECURITY - Add @PreAuthorize ownership check to prevent IDOR
        return ResponseEntity.ok(walletService.getWalletById(walletId));
    }

    @PostMapping(value = "/deposit", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<TransactionResponse> submitDeposit(
            @RequestParam("walletId") Long walletId,
            @RequestParam("amount") BigDecimal amount,
            @RequestParam("paymentMethod") String paymentMethod,
            @RequestParam("last6Digits") String last6Digits,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam("receipt") MultipartFile receipt
    ) {
        // TODO: SECURITY - Derive walletId from authenticated principal rather than request param
        TransactionResponse tx = walletService.submitLocalDeposit(
                walletId, amount, paymentMethod, last6Digits, description, receipt);
        return ResponseEntity.status(HttpStatus.CREATED).body(tx);
    }

    @PostMapping("/transfer")
    public ResponseEntity<TransactionResponse> transfer(
            @RequestHeader(value = "X-Idempotency-Key", required = false) String headerIdempotencyKey,
            @Valid @RequestBody TransferRequest request
    ) {
        // TODO: SECURITY - Enforce X-Idempotency-Key and Step-Up MFA (PIN/OTP) for transfers > 500,000 MMK
        String effectiveKey = (headerIdempotencyKey != null && !headerIdempotencyKey.isBlank())
                ? headerIdempotencyKey
                : request.idempotencyKey();
        TransferRequest effectiveRequest = new TransferRequest(
                request.senderWalletId(),
                request.recipientWalletNumber(),
                request.amount(),
                request.description(),
                effectiveKey
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(walletService.transfer(effectiveRequest));
    }

    @GetMapping("/{walletId}/transactions")
    public ResponseEntity<List<TransactionResponse>> getWalletTransactions(@PathVariable Long walletId) {
        // TODO: SECURITY - Add @PreAuthorize ownership check to prevent IDOR
        return ResponseEntity.ok(walletService.getWalletTransactions(walletId));
    }

    @GetMapping("/transactions/{transactionId}/receipt")
    public ResponseEntity<Resource> getReceiptImage(@PathVariable Long transactionId) {
        // TODO: SECURITY - Verify caller owns this deposit transaction or has ROLE_BUSINESS
        ReceiptResourceData data = walletService.getTransactionReceipt(transactionId);
        return ResponseEntity.ok()
                .contentType(data.mediaType())
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + data.filename() + "\"")
                .body(data.resource());
    }
}
