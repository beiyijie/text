package com.apitestforge.modules.report;

import java.math.BigDecimal;
import java.util.List;

public record ProjectReportResponse(
        Long projectId,
        int recentRuns,
        int totalCases,
        int passed,
        int failed,
        BigDecimal passRate,
        List<TestResultResponse> recentFailures,
        List<TestResultResponse> slowestResults
) {
}
