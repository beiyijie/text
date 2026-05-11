package com.apitestforge.modules.report;

import com.apitestforge.common.BusinessException;
import com.apitestforge.common.JsonUtils;
import com.apitestforge.modules.execution.TestResult;
import com.apitestforge.modules.execution.TestResultMapper;
import com.apitestforge.modules.execution.TestRun;
import com.apitestforge.modules.execution.TestRunMapper;
import com.apitestforge.modules.project.ProjectService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ReportService {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };
    private static final Set<String> SENSITIVE_HEADERS = Set.of("authorization", "token", "cookie", "x-api-key");

    private final TestRunMapper testRunMapper;
    private final TestResultMapper testResultMapper;
    private final ProjectService projectService;

    public ReportService(TestRunMapper testRunMapper, TestResultMapper testResultMapper, ProjectService projectService) {
        this.testRunMapper = testRunMapper;
        this.testResultMapper = testResultMapper;
        this.projectService = projectService;
    }

    public List<RunSummaryResponse> listRuns(Long projectId) {
        projectService.requireOwnedProject(projectId);
        return testRunMapper.selectList(new LambdaQueryWrapper<TestRun>()
                        .eq(TestRun::getProjectId, projectId)
                        .orderByDesc(TestRun::getId))
                .stream()
                .map(RunSummaryResponse::from)
                .toList();
    }

    public RunReportResponse getRunReport(Long runId) {
        TestRun run = requireRun(runId);
        projectService.requireOwnedProject(run.getProjectId());
        List<TestResult> results = testResultMapper.selectList(new LambdaQueryWrapper<TestResult>()
                .eq(TestResult::getRunId, runId)
                .orderByAsc(TestResult::getId));
        return buildRunReport(run, results);
    }

    public ProjectReportResponse getProjectReport(Long projectId) {
        projectService.requireOwnedProject(projectId);
        List<TestRun> runs = testRunMapper.selectList(new LambdaQueryWrapper<TestRun>()
                .eq(TestRun::getProjectId, projectId)
                .orderByDesc(TestRun::getId)
                .last("LIMIT 20"));
        List<Long> runIds = runs.stream().map(TestRun::getId).toList();
        List<TestResult> results = runIds.isEmpty() ? List.of() : testResultMapper.selectList(new LambdaQueryWrapper<TestResult>()
                .in(TestResult::getRunId, runIds));
        int total = results.size();
        int passed = (int) results.stream().filter(result -> "PASSED".equals(result.getAssertResult())).count();
        int failed = total - passed;
        return new ProjectReportResponse(
                projectId,
                runs.size(),
                total,
                passed,
                failed,
                passRate(passed, total),
                results.stream()
                        .filter(result -> "FAILED".equals(result.getAssertResult()))
                        .sorted(Comparator.comparing(TestResult::getId).reversed())
                        .limit(10)
                        .map(this::toResponse)
                        .toList(),
                results.stream()
                        .sorted(Comparator.comparing(TestResult::getResponseTimeMs, Comparator.nullsLast(Long::compareTo)).reversed())
                        .limit(10)
                        .map(this::toResponse)
                        .toList()
        );
    }

    public RunReportResponse buildRunReport(TestRun run, List<TestResult> rawResults) {
        List<TestResultResponse> results = rawResults.stream().map(this::toResponse).toList();
        List<TestResultResponse> failures = results.stream()
                .filter(result -> "FAILED".equals(result.assertResult()))
                .toList();
        int total = results.size();
        int failed = failures.size();
        int passed = total - failed;
        return new RunReportResponse(RunSummaryResponse.from(run), total, passed, failed, passRate(passed, total), results, failures);
    }

    private TestRun requireRun(Long runId) {
        TestRun run = testRunMapper.selectById(runId);
        if (run == null) {
            throw new BusinessException(404, "Run not found");
        }
        return run;
    }

    private TestResultResponse toResponse(TestResult result) {
        return TestResultResponse.from(result, maskHeaders(result.getRequestHeadersJson()));
    }

    private String maskHeaders(String headersJson) {
        if (headersJson == null || headersJson.isBlank()) {
            return "{}";
        }
        try {
            Map<String, Object> headers = new LinkedHashMap<>(MAPPER.readValue(headersJson, MAP_TYPE));
            headers.replaceAll((key, value) -> SENSITIVE_HEADERS.contains(key.toLowerCase()) ? "******" : value);
            return JsonUtils.toJson(headers);
        } catch (Exception ex) {
            return "{}";
        }
    }

    private BigDecimal passRate(int passed, int total) {
        if (total == 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(passed * 100.0 / total).setScale(2, RoundingMode.HALF_UP);
    }
}
