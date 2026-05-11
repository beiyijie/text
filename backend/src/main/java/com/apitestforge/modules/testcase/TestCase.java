package com.apitestforge.modules.testcase;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("test_case")
public class TestCase {
    private Long id;
    private Long apiId;
    private String name;
    private String caseType;
    private String priority;
    private Boolean enabled;
    private String requestHeadersJson;
    private String requestParamsJson;
    private String requestBodyJson;
    private Integer expectedStatus;
    private String assertRulesJson;
    private String description;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
