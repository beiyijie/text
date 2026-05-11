package com.apitestforge.modules.performance;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record PerformanceTestResponse(
        Long id,
        Long projectId,
        Long apiId,
        Long envId,
        Long caseId,
        String status,
        Integer concurrency,
        Integer durationSeconds,
        Integer totalRequests,
        Integer successRequests,
        Integer failedRequests,
        BigDecimal qps,
        BigDecimal avgResponseTimeMs,
        Long minResponseTimeMs,
        Long maxResponseTimeMs,
        Long p95ResponseTimeMs,
        LocalDateTime startedAt,
        LocalDateTime finishedAt,
        List<PerformanceErrorResponse> errors) {
    static PerformanceTestResponse from(PerformanceTest test, List<PerformanceTestError> errors) {
        return new PerformanceTestResponse(
                test.getId(),
                test.getProjectId(),
                test.getApiId(),
                test.getEnvId(),
                test.getCaseId(),
                test.getStatus(),
                test.getConcurrency(),
                test.getDurationSeconds(),
                test.getTotalRequests(),
                test.getSuccessRequests(),
                test.getFailedRequests(),
                test.getQps(),
                test.getAvgResponseTimeMs(),
                test.getMinResponseTimeMs(),
                test.getMaxResponseTimeMs(),
                test.getP95ResponseTimeMs(),
                test.getStartedAt(),
                test.getFinishedAt(),
                errors.stream().map(PerformanceErrorResponse::from).toList()
        );
    }
}
