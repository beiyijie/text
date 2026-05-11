package com.apitestforge.modules.performance;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("performance_test")
public class PerformanceTest {
    private Long id;
    private Long projectId;
    private Long apiId;
    private Long envId;
    private Long caseId;
    private String status;
    private Integer concurrency;
    private Integer durationSeconds;
    private Integer totalRequests;
    private Integer successRequests;
    private Integer failedRequests;
    private BigDecimal qps;
    private BigDecimal avgResponseTimeMs;
    private Long minResponseTimeMs;
    private Long maxResponseTimeMs;
    private Long p95ResponseTimeMs;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private Long createdBy;
}
