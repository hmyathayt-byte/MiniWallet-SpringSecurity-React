package com.miniwallet.dto;

public final class ReportDtos {

    private ReportDtos() {
    }

    public record ReportNotImplementedResponse(
            String message,
            String reportType,
            String format,
            int recordCount
    ) {
    }
}
