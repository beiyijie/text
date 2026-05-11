package com.apitestforge.modules.report;

import com.apitestforge.modules.execution.TestResult;

public record TestResultResponse(
        Long id,
        Long caseId,
        Long apiId,
        String requestUrl,
        String requestMethod,
        String requestHeadersJson,
        String requestBody,
        Integer responseStatus,
        String responseBody,
        Long responseTimeMs,
        String assertResult,
        String failReason
) {
    public static TestResultResponse from(TestResult result, String maskedHeadersJson) {
        return new TestResultResponse(
                result.getId(),
                result.getCaseId(),
                result.getApiId(),
                result.getRequestUrl(),
                result.getRequestMethod(),
                maskedHeadersJson,
                result.getRequestBody(),
                result.getResponseStatus(),
                result.getResponseBody(),
                result.getResponseTimeMs(),
                result.getAssertResult(),
                result.getFailReason()
        );
    }
}
