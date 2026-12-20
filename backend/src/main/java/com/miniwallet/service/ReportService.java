package com.miniwallet.service;

import com.miniwallet.dto.BusinessDtos.UserProfitSummaryResponse;
import com.miniwallet.dto.ReportDtos.ReportNotImplementedResponse;
import com.miniwallet.dto.SecurityDtos.SecurityEventResponse;
import com.miniwallet.dto.WalletDtos.TransactionResponse;
import com.miniwallet.exception.BadRequestException;
import lombok.RequiredArgsConstructor;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final BusinessService businessService;
    private final SecurityAdminService securityAdminService;
    @Transactional(readOnly = true)
    public byte[] generateProfitPdf() {

        List<UserProfitSummaryResponse> records =
                businessService.getProfitByUser("profit", "desc", null);

        List<Map<String, ?>> reportRows = new ArrayList<>();

        for (UserProfitSummaryResponse row : records) {
            Map<String, Object> data = new LinkedHashMap<>();

            data.put("userId", row.userId());
            data.put("username", row.username());
            data.put("fullName", row.fullName());
            data.put("walletNumber", row.walletNumber());
            data.put("walletStatus",
                    row.walletStatus() == null ? "" : row.walletStatus().toString());
            data.put("accountStatus",
                    row.accountStatus() == null ? "" : row.accountStatus().toString());
            data.put("transactionCount", row.transactionCount());
            data.put("totalVolume", row.totalVolume());
            data.put("totalProfit", row.totalProfit());
            data.put("avgFeePerTx", row.avgFeePerTx());
            data.put("lastTransactionAt",
                    row.lastTransactionAt() == null
                            ? ""
                            : row.lastTransactionAt().toString());

            reportRows.add(data);
        }

        try (InputStream inputStream =
                getClass().getResourceAsStream("/reports/profit_report.jrxml")) {

           if (inputStream == null) {
               throw new IllegalStateException(
                       "profit_report.jrxml not found in resources/reports");
           }

           JasperReport jasperReport =
                   JasperCompileManager.compileReport(inputStream);

           JRMapCollectionDataSource dataSource =
                   new JRMapCollectionDataSource(reportRows);

           JasperPrint jasperPrint =
                   JasperFillManager.fillReport(
                           jasperReport,
                           new HashMap<>(),
                           dataSource
                   );

           return JasperExportManager.exportReportToPdf(jasperPrint);

       } catch (JRException | IOException e) {
           e.printStackTrace();
           throw new IllegalStateException("Failed to generate profit PDF", e);
       }
    }
    @Transactional(readOnly = true)
    public byte[] generateTransactionsPdf(
            String status,
            String type,
            Long userId,
            LocalDate startDate,
            LocalDate endDate
    ) {
        List<TransactionResponse> records = businessService.getAllTransactions(
                status,
                type,
                userId,
                null,
                startDate,
                endDate,
                "createdAt",
                "desc"
        );

        List<Map<String, ?>> reportRows = new ArrayList<>();

        for (TransactionResponse row : records) {
            Map<String, Object> data = new LinkedHashMap<>();

            data.put("id", row.id());
            data.put("referenceCode", row.referenceCode());
            data.put("type", row.type() == null ? "" : row.type().toString());
            data.put("status", row.status() == null ? "" : row.status().toString());
            data.put("amount", row.amount());
            data.put("platformFee", row.platformFee());
            data.put("netAmount", row.netAmount());
            data.put("currency", row.currency());
            data.put("senderUsername", row.senderUsername());
            data.put("senderWalletNumber", row.senderWalletNumber());
            data.put("receiverUsername", row.receiverUsername());
            data.put("receiverWalletNumber", row.receiverWalletNumber());
            data.put("description", row.description());
            data.put("paymentMethod", row.paymentMethod());
            data.put(
                    "createdAt",
                    row.createdAt() == null ? "" : row.createdAt().toString()
            );

            reportRows.add(data);
        }

        try (InputStream inputStream =
                     getClass().getResourceAsStream("/reports/transactions_report.jrxml")) {

            if (inputStream == null) {
                throw new IllegalStateException(
                        "transactions_report.jrxml not found in resources/reports"
                );
            }

            JasperReport jasperReport =
                    JasperCompileManager.compileReport(inputStream);

            JRMapCollectionDataSource dataSource =
                    new JRMapCollectionDataSource(reportRows);

            JasperPrint jasperPrint = JasperFillManager.fillReport(
                    jasperReport,
                    new HashMap<>(),
                    dataSource
            );

            return JasperExportManager.exportReportToPdf(jasperPrint);

        } catch (JRException | IOException e) {
            throw new IllegalStateException(
                    "Failed to generate transactions PDF: " + e.getMessage(),
                    e
            );
        }
    }

@Transactional(readOnly = true)
public byte[] generateProfitCsv() {

    List<UserProfitSummaryResponse> records =
            businessService.getProfitByUser("profit", "desc", null);

    StringBuilder csv = new StringBuilder();

    // UTF-8 BOM helps Excel display UTF-8 text correctly
    csv.append('\uFEFF');

    // CSV column headers
    csv.append("User ID,Username,Full Name,Wallet Number,")
       .append("Wallet Status,Account Status,Transaction Count,")
       .append("Total Volume,Total Profit,Average Fee Per Transaction,")
       .append("Last Transaction At\n");

    for (UserProfitSummaryResponse row : records) {
        csv.append(csvCell(row.userId()))
           .append(",").append(csvCell(row.username()))
           .append(",").append(csvCell(row.fullName()))
           .append(",").append(csvCell(row.walletNumber()))
           .append(",").append(csvCell(row.walletStatus()))
           .append(",").append(csvCell(row.accountStatus()))
           .append(",").append(csvCell(row.transactionCount()))
           .append(",").append(csvCell(row.totalVolume()))
           .append(",").append(csvCell(row.totalProfit()))
           .append(",").append(csvCell(row.avgFeePerTx()))
           .append(",").append(csvCell(row.lastTransactionAt()))
           .append("\n");
    }

    return csv.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
}
private String csvCell(Object value) {
    if (value == null) {
        return "\"\"";
    }

    String text = value.toString();
    return "\"" + text.replace("\"", "\"\"") + "\"";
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
