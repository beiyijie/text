package com.apitestforge.modules.performance;

public record PerformanceErrorResponse(String errorMessage, Integer count) {
    static PerformanceErrorResponse from(PerformanceTestError error) {
        return new PerformanceErrorResponse(error.getErrorMessage(), error.getCount());
    }
}
