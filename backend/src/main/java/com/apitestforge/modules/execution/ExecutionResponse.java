package com.apitestforge.modules.execution;

import java.math.BigDecimal;

public record ExecutionResponse(Long runId, String status, int total, int passed, int failed, BigDecimal passRate) {
    public static ExecutionResponse from(TestRun run) {
        return new ExecutionResponse(run.getId(), run.getStatus(), run.getTotal(), run.getPassed(), run.getFailed(), run.getPassRate());
    }
}
