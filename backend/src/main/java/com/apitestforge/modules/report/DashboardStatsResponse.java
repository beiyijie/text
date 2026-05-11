package com.apitestforge.modules.report;

import com.apitestforge.modules.execution.TestRun;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record DashboardStatsResponse(
        long projectCount,
        long endpointCount,
        long caseCount,
        BigDecimal passRate,
        List<RecentRun> recentRuns
) {
    public record RecentRun(
            Long id,
            Long projectId,
            String runType,
            Long targetId,
            String status,
            Integer total,
            Integer passed,
            Integer failed,
            BigDecimal passRate,
            LocalDateTime startedAt
    ) {
        public static RecentRun from(TestRun run) {
            return new RecentRun(
                    run.getId(),
                    run.getProjectId(),
                    run.getRunType(),
                    run.getTargetId(),
                    run.getStatus(),
                    run.getTotal(),
                    run.getPassed(),
                    run.getFailed(),
                    run.getPassRate(),
                    run.getStartedAt()
            );
        }
    }
}
