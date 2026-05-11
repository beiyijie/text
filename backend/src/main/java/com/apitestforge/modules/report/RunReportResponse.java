package com.apitestforge.modules.report;

import java.math.BigDecimal;
import java.util.List;

public record RunReportResponse(
        RunSummaryResponse run,
        int total,
        int passed,
        int failed,
        BigDecimal passRate,
        List<TestResultResponse> results,
        List<TestResultResponse> failures
) {
}
