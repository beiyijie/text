package com.apitestforge.modules.report;

import com.apitestforge.modules.execution.TestResult;
import com.apitestforge.modules.execution.TestRun;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ReportServiceTest {
    @Test
    void aggregatesRunReportTotalsAndFailures() {
        ReportService reportService = new ReportService(null, null, null, null, null, null);
        TestRun run = new TestRun();
        run.setId(10L);
        run.setStatus("FINISHED");

        TestResult firstPassed = result(1L, "PASSED", null);
        TestResult secondPassed = result(2L, "PASSED", null);
        TestResult failed = result(3L, "FAILED", "Status expected 200 but was 500");

        RunReportResponse report = reportService.buildRunReport(run, List.of(firstPassed, secondPassed, failed));

        assertThat(report.total()).isEqualTo(3);
        assertThat(report.passed()).isEqualTo(2);
        assertThat(report.failed()).isEqualTo(1);
        assertThat(report.passRate()).isEqualByComparingTo(new BigDecimal("66.67"));
        assertThat(report.failures()).hasSize(1);
        assertThat(report.failures().get(0).failReason()).contains("500");
    }

    private TestResult result(Long id, String assertResult, String failReason) {
        TestResult result = new TestResult();
        result.setId(id);
        result.setCaseId(id);
        result.setApiId(100L);
        result.setRequestUrl("http://localhost/demo");
        result.setRequestMethod("GET");
        result.setRequestHeadersJson("{\"Authorization\":\"Bearer secret\",\"X-Trace\":\"abc\"}");
        result.setRequestBody("{}");
        result.setResponseStatus("PASSED".equals(assertResult) ? 200 : 500);
        result.setResponseBody("{}");
        result.setResponseTimeMs(20L);
        result.setAssertResult(assertResult);
        result.setFailReason(failReason);
        return result;
    }
}
