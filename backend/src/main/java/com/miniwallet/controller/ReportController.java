
package com.miniwallet.controller;

import com.miniwallet.dto.ReportDtos.ReportNotImplementedResponse;
import com.miniwallet.exception.BadRequestException;
import com.miniwallet.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/transactions/export")
    public ResponseEntity<byte[]> exportTransactions(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @RequestParam(defaultValue = "pdf") String format
    ) {
        if ("csv".equalsIgnoreCase(format)) {
            byte[] csv = reportService.generateTransactionsCsv(
                    status, type, userId, search,
                    startDate, endDate, sortBy, sortDir
            );

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"transactions-report.csv\"")
                    .body(csv);
        }

        if ("pdf".equalsIgnoreCase(format)) {
            byte[] pdf = reportService.generateTransactionsPdf(
                    status, type, userId, search,
                    startDate, endDate, sortBy, sortDir
            );

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"transactions-report.pdf\"")
                    .body(pdf);
        }

        throw new BadRequestException(
                "Unsupported export format. Allowed: pdf, csv"
        );
    }

    @GetMapping("/profit-by-user/export")
    public ResponseEntity<byte[]> exportProfitByUser(
            @RequestParam(defaultValue = "profit") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long userId,
            @RequestParam(defaultValue = "pdf") String format
    ) {
        if ("csv".equalsIgnoreCase(format)) {
            byte[] csv = reportService.generateProfitCsv(
                    sortBy, sortDir, search, userId
            );

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"profit-report.csv\"")
                    .body(csv);
        }

        if ("pdf".equalsIgnoreCase(format)) {
            byte[] pdf = reportService.generateProfitPdf(
                    sortBy, sortDir, search, userId
            );

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"profit-report.pdf\"")
                    .body(pdf);
        }

        throw new BadRequestException(
                "Unsupported export format. Allowed: pdf, csv"
        );
    }

    @GetMapping("/threats/export")
    public ResponseEntity<ReportNotImplementedResponse> exportThreats(
            @RequestParam(required = false) String severity,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "csv") String format
    ) {
        ReportNotImplementedResponse body =
                reportService.prepareThreatsReportStub(
                        severity, startDate, endDate, format
                );

        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(body);
    }
}
