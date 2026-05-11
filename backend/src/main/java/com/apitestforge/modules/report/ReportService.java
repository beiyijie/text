package com.apitestforge.modules.report;

import com.apitestforge.common.BusinessException;
import com.apitestforge.common.JsonUtils;
import com.apitestforge.modules.auth.SecurityUtils;
import com.apitestforge.modules.execution.TestResult;
import com.apitestforge.modules.execution.TestResultMapper;
import com.apitestforge.modules.execution.TestRun;
import com.apitestforge.modules.execution.TestRunMapper;
import com.apitestforge.modules.endpoint.ApiEndpoint;
import com.apitestforge.modules.endpoint.ApiEndpointMapper;
import com.apitestforge.modules.project.Project;
import com.apitestforge.modules.project.ProjectMapper;
import com.apitestforge.modules.project.ProjectService;
import com.apitestforge.modules.testcase.TestCase;
import com.apitestforge.modules.testcase.TestCaseMapper;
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
    private final ProjectMapper projectMapper;
    private final ApiEndpointMapper endpointMapper;
    private final TestCaseMapper testCaseMapper;

    public ReportService(TestRunMapper testRunMapper, TestResultMapper testResultMapper, ProjectService projectService,
                         ProjectMapper projectMapper, ApiEndpointMapper endpointMapper, TestCaseMapper testCaseMapper) {
        this.testRunMapper = testRunMapper;
        this.testResultMapper = testResultMapper;
        this.projectService = projectService;
        this.projectMapper = projectMapper;
        this.endpointMapper = endpointMapper;
        this.testCaseMapper = testCaseMapper;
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

    public DashboardStatsResponse getDashboardStats() {
        Long userId = SecurityUtils.currentUserId();
        List<Project> projects = projectMapper.selectList(new LambdaQueryWrapper<Project>()
                .eq(Project::getOwnerId, userId));
        List<Long> projectIds = projects.stream().map(Project::getId).toList();
        long projectCount = projects.size();
        if (projectIds.isEmpty()) {
            return new DashboardStatsResponse(0, 0, 0, BigDecimal.ZERO, List.of());
        }
        List<ApiEndpoint> endpoints = endpointMapper.selectList(new LambdaQueryWrapper<ApiEndpoint>()
                .in(ApiEndpoint::getProjectId, projectIds));
        List<Long> endpointIds = endpoints.stream().map(ApiEndpoint::getId).toList();
        long endpointCount = endpoints.size();
        long caseCount = endpointIds.isEmpty() ? 0 : testCaseMapper.selectCount(new LambdaQueryWrapper<TestCase>()
                .in(TestCase::getApiId, endpointIds));
        List<TestRun> allRuns = testRunMapper.selectList(new LambdaQueryWrapper<TestRun>()
                .in(TestRun::getProjectId, projectIds)
                .orderByDesc(TestRun::getId).last("LIMIT 100"));
        BigDecimal passRate = BigDecimal.ZERO;
        if (!allRuns.isEmpty()) {
            int totalPassed = allRuns.stream().mapToInt(TestRun::getPassed).sum();
            int totalCases = allRuns.stream().mapToInt(TestRun::getTotal).sum();
            if (totalCases > 0) {
                passRate = BigDecimal.valueOf(totalPassed * 100.0 / totalCases).setScale(2, RoundingMode.HALF_UP);
            }
        }
        List<TestRun> recentRuns = testRunMapper.selectList(new LambdaQueryWrapper<TestRun>()
                .in(TestRun::getProjectId, projectIds)
                .orderByDesc(TestRun::getId).last("LIMIT 10"));
        return new DashboardStatsResponse(projectCount, endpointCount, caseCount, passRate,
                recentRuns.stream().map(DashboardStatsResponse.RecentRun::from).toList());
    }

    public List<RunSummaryResponse> listEndpointRuns(Long apiId) {
        ApiEndpoint endpoint = endpointMapper.selectById(apiId);
        if (endpoint == null) {
            throw new BusinessException(404, "Endpoint not found");
        }
        projectService.requireOwnedProject(endpoint.getProjectId());
        return testRunMapper.selectList(new LambdaQueryWrapper<TestRun>()
                .eq(TestRun::getRunType, "ENDPOINT").eq(TestRun::getTargetId, apiId)
                .orderByDesc(TestRun::getId))
                .stream().map(RunSummaryResponse::from).toList();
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
