package com.apitestforge.modules.report;

import com.apitestforge.modules.execution.TestRun;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RunSummaryResponse(
        Long id,
        Long projectId,
        Long envId,
        String runType,
        Long targetId,
        String status,
        Integer total,
        Integer passed,
        Integer failed,
        BigDecimal passRate,
        LocalDateTime startedAt,
        LocalDateTime finishedAt
) {
    public static RunSummaryResponse from(TestRun run) {
        return new RunSummaryResponse(
                run.getId(),
                run.getProjectId(),
                run.getEnvId(),
                run.getRunType(),
                run.getTargetId(),
                run.getStatus(),
                run.getTotal(),
                run.getPassed(),
                run.getFailed(),
                run.getPassRate(),
                run.getStartedAt(),
                run.getFinishedAt()
        );
    }
}
