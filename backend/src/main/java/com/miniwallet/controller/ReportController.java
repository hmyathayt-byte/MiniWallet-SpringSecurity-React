package com.miniwallet.controller;

import com.miniwallet.dto.ReportDtos.ReportNotImplementedResponse;
import com.miniwallet.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

// TODO: SECURITY - Protect /api/reports/** by role (ROLE_BUSINESS for profit/tx exports, ROLE_SEC_ADMIN for threat exports)
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/transactions/export")
    public ResponseEntity<ReportNotImplementedResponse> exportTransactions(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "csv") String format
    ) {
        // TODO: REPORT - Generate PDF/CSV byte stream here and return Content-Disposition attachment
        ReportNotImplementedResponse body = reportService.prepareTransactionsReportStub(
                userId, startDate, endDate, format);
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(body);
    }

    @GetMapping("/profit-by-user/export")
    public ResponseEntity<ReportNotImplementedResponse> exportProfitByUser(
            @RequestParam(defaultValue = "profit") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @RequestParam(defaultValue = "csv") String format
    ) {
        // TODO: REPORT - Generate PDF/CSV byte stream here and return Content-Disposition attachment
        ReportNotImplementedResponse body = reportService.prepareProfitByUserReportStub(
                sortBy, sortDir, format);
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(body);
    }

    @GetMapping("/threats/export")
    public ResponseEntity<ReportNotImplementedResponse> exportThreats(
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "csv") String format
    ) {
        // TODO: REPORT - Generate PDF/CSV byte stream here and return Content-Disposition attachment
        ReportNotImplementedResponse body = reportService.prepareThreatsReportStub(
                severity, startDate, endDate, format);
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(body);
    }
}
