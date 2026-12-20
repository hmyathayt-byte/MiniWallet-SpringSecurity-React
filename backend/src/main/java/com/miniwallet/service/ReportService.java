package com.miniwallet.service;

import com.miniwallet.dto.BusinessDtos.UserProfitSummaryResponse;
import com.miniwallet.dto.ReportDtos.ReportNotImplementedResponse;
import com.miniwallet.dto.SecurityDtos.SecurityEventResponse;
import com.miniwallet.dto.WalletDtos.TransactionResponse;
import com.miniwallet.exception.BadRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final BusinessService businessService;
    private final SecurityAdminService securityAdminService;

    @Transactional(readOnly = true)
    public ReportNotImplementedResponse prepareTransactionsReportStub(
            Long userId,
            LocalDate startDate,
            LocalDate endDate,
            String format
    ) {
        String normalizedFormat = validateFormat(format);
        List<TransactionResponse> records = businessService.getAllTransactions(
                null, null, userId, null, startDate, endDate, "createdAt", "desc");

        // TODO: REPORT - Generate PDF/CSV byte stream here from `records`
        return new ReportNotImplementedResponse(
                "Report generation not implemented yet",
                "transactions",
                normalizedFormat,
                records.size()
        );
    }

    @Transactional(readOnly = true)
    public ReportNotImplementedResponse prepareProfitByUserReportStub(
            String sortBy,
            String sortDir,
            String format
    ) {
        String normalizedFormat = validateFormat(format);
        List<UserProfitSummaryResponse> records = businessService.getProfitByUser(sortBy, sortDir, null);

        // TODO: REPORT - Generate PDF/CSV byte stream here from `records`
        return new ReportNotImplementedResponse(
                "Report generation not implemented yet",
                "profit-by-user",
                normalizedFormat,
                records.size()
        );
    }

    @Transactional(readOnly = true)
    public ReportNotImplementedResponse prepareThreatsReportStub(
            String severity,
            LocalDate startDate,
            LocalDate endDate,
            String format
    ) {
        String normalizedFormat = validateFormat(format);
        List<SecurityEventResponse> records = securityAdminService.getEventsForExport(severity, startDate, endDate);

        // TODO: REPORT - Generate PDF/CSV byte stream here from `records`
        return new ReportNotImplementedResponse(
                "Report generation not implemented yet",
                "threats",
                normalizedFormat,
                records.size()
        );
    }

    private String validateFormat(String format) {
        String fmt = (format == null || format.isBlank()) ? "csv" : format.trim().toLowerCase(Locale.ROOT);
        if (!"csv".equals(fmt) && !"pdf".equals(fmt)) {
            throw new BadRequestException("Unsupported export format '" + format + "'. Allowed: pdf, csv");
        }
        return fmt;
    }
}
