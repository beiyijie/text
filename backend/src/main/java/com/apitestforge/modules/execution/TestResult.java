package com.apitestforge.modules.execution;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("test_result")
public class TestResult {
    private Long id;
    private Long runId;
    private Long caseId;
    private Long apiId;
    private String requestUrl;
    private String requestMethod;
    private String requestHeadersJson;
    private String requestBody;
    private Integer responseStatus;
    private String responseBody;
    private Long responseTimeMs;
    private String assertResult;
    private String failReason;
    private LocalDateTime createdAt;
}
