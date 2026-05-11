package com.apitestforge.modules.performance;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PerformanceMetricsTest {
    @Test
    void calculatesSummaryMetrics() {
        PerformanceMetrics metrics = PerformanceMetrics.from(List.of(
                new PerformanceSample(true, 10, ""),
                new PerformanceSample(true, 20, ""),
                new PerformanceSample(false, 30, "HTTP 500"),
                new PerformanceSample(true, 40, ""),
                new PerformanceSample(false, 100, "timeout")
        ), 1000);

        assertThat(metrics.totalRequests()).isEqualTo(5);
        assertThat(metrics.successRequests()).isEqualTo(3);
        assertThat(metrics.failedRequests()).isEqualTo(2);
        assertThat(metrics.qps()).isEqualByComparingTo(new BigDecimal("5.00"));
        assertThat(metrics.avgResponseTimeMs()).isEqualByComparingTo(new BigDecimal("40.00"));
        assertThat(metrics.minResponseTimeMs()).isEqualTo(10);
        assertThat(metrics.maxResponseTimeMs()).isEqualTo(100);
        assertThat(metrics.p95ResponseTimeMs()).isEqualTo(100);
    }
}
