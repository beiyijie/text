package com.apitestforge.modules.performance;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record PerformanceTestRequest(
        @NotNull Long envId,
        Long caseId,
        @NotNull @Min(1) @Max(200) Integer concurrency,
        @NotNull @Min(1) @Max(600) Integer durationSeconds) {
}
