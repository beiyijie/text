package com.apitestforge.modules.performance;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

record PerformanceMetrics(
        int totalRequests,
        int successRequests,
        int failedRequests,
        BigDecimal qps,
        BigDecimal avgResponseTimeMs,
        long minResponseTimeMs,
        long maxResponseTimeMs,
        long p95ResponseTimeMs) {

    static PerformanceMetrics from(List<PerformanceSample> samples, long elapsedMs) {
        int total = samples.size();
        int success = (int) samples.stream().filter(PerformanceSample::success).count();
        int failed = total - success;
        if (total == 0) {
            return new PerformanceMetrics(0, 0, 0, BigDecimal.ZERO, BigDecimal.ZERO, 0, 0, 0);
        }
        List<Long> timings = samples.stream()
                .map(PerformanceSample::responseTimeMs)
                .sorted(Comparator.naturalOrder())
                .toList();
        BigDecimal avg = BigDecimal.valueOf(timings.stream().mapToLong(Long::longValue).average().orElse(0))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal qps = elapsedMs <= 0
                ? BigDecimal.ZERO
                : BigDecimal.valueOf(total * 1000.0 / elapsedMs).setScale(2, RoundingMode.HALF_UP);
        int p95Index = Math.max(0, (int) Math.ceil(timings.size() * 0.95) - 1);
        return new PerformanceMetrics(
                total,
                success,
                failed,
                qps,
                avg,
                timings.get(0),
                timings.get(timings.size() - 1),
                timings.get(p95Index)
        );
    }
}
