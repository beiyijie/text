package com.apitestforge.modules.testcase;

public record TestCaseResponse(
        Long id,
        Long apiId,
        String name,
        String caseType,
        String priority,
        Boolean enabled,
        String requestHeadersJson,
        String requestParamsJson,
        String requestBodyJson,
        Integer expectedStatus,
        String assertRulesJson,
        String description) {
    public static TestCaseResponse from(TestCase testCase) {
        return new TestCaseResponse(
                testCase.getId(),
                testCase.getApiId(),
                testCase.getName(),
                testCase.getCaseType(),
                testCase.getPriority(),
                testCase.getEnabled(),
                testCase.getRequestHeadersJson(),
                testCase.getRequestParamsJson(),
                testCase.getRequestBodyJson(),
                testCase.getExpectedStatus(),
                testCase.getAssertRulesJson(),
                testCase.getDescription());
    }
}
