package com.apitestforge.modules.generation;

import com.apitestforge.modules.testcase.TestCaseRequest;

public record CaseDraft(
        String name,
        String caseType,
        String priority,
        String requestHeadersJson,
        String requestParamsJson,
        String requestBodyJson,
        Integer expectedStatus,
        String assertRulesJson,
        String description) {
    public TestCaseRequest toRequest() {
        return new TestCaseRequest(
                name,
                caseType,
                priority,
                true,
                requestHeadersJson,
                requestParamsJson,
                requestBodyJson,
                expectedStatus,
                assertRulesJson,
                description);
    }
}
