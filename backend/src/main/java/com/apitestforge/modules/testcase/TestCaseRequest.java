package com.apitestforge.modules.testcase;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record TestCaseRequest(
        @NotBlank String name,
        @NotBlank String caseType,
        @NotBlank String priority,
        Boolean enabled,
        String requestHeadersJson,
        String requestParamsJson,
        String requestBodyJson,
        @NotNull @Min(100) @Max(599) Integer expectedStatus,
        String assertRulesJson,
        String description) {
}
