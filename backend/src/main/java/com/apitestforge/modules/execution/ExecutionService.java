package com.apitestforge.modules.execution;

import com.apitestforge.common.BusinessException;
import com.apitestforge.common.JsonUtils;
import com.apitestforge.modules.auth.SecurityUtils;
import com.apitestforge.modules.endpoint.ApiEndpoint;
import com.apitestforge.modules.endpoint.ApiEndpointMapper;
import com.apitestforge.modules.endpoint.ApiModule;
import com.apitestforge.modules.endpoint.ApiModuleMapper;
import com.apitestforge.modules.endpoint.EndpointService;
import com.apitestforge.modules.environment.Environment;
import com.apitestforge.modules.environment.EnvironmentMapper;
import com.apitestforge.modules.project.ProjectService;
import com.apitestforge.modules.testcase.TestCase;
import com.apitestforge.modules.testcase.TestCaseMapper;
import com.apitestforge.modules.testcase.TestCaseService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ExecutionService {
    private final EndpointService endpointService;
    private final ProjectService projectService;
    private final TestCaseService testCaseService;
    private final TestCaseMapper testCaseMapper;
    private final EnvironmentMapper environmentMapper;
    private final ApiEndpointMapper endpointMapper;
    private final ApiModuleMapper moduleMapper;
    private final TestRunMapper testRunMapper;
    private final TestResultMapper testResultMapper;
    private final VariableResolver variableResolver;
    private final AssertionEvaluator assertionEvaluator;
    private final HttpExecutionClient httpExecutionClient;

    public ExecutionService(EndpointService endpointService, ProjectService projectService, TestCaseService testCaseService,
                            TestCaseMapper testCaseMapper, EnvironmentMapper environmentMapper, ApiEndpointMapper endpointMapper,
                            ApiModuleMapper moduleMapper, TestRunMapper testRunMapper,
                            TestResultMapper testResultMapper, VariableResolver variableResolver, AssertionEvaluator assertionEvaluator,
                            HttpExecutionClient httpExecutionClient) {
        this.endpointService = endpointService;
        this.projectService = projectService;
        this.testCaseService = testCaseService;
        this.testCaseMapper = testCaseMapper;
        this.environmentMapper = environmentMapper;
        this.endpointMapper = endpointMapper;
        this.moduleMapper = moduleMapper;
        this.testRunMapper = testRunMapper;
        this.testResultMapper = testResultMapper;
        this.variableResolver = variableResolver;
        this.assertionEvaluator = assertionEvaluator;
        this.httpExecutionClient = httpExecutionClient;
    }

    public ExecutionResponse executeCase(Long caseId, Long envId) {
        TestCase testCase = testCaseService.requireCase(caseId);
        ApiEndpoint endpoint = endpointService.requireEndpoint(testCase.getApiId());
        endpointService.getEndpoint(endpoint.getId());
        Environment environment = requireEnvironment(envId, endpoint.getProjectId());
        return execute("CASE", caseId, endpoint.getProjectId(), environment, List.of(testCase));
    }

    public ExecutionResponse executeEndpoint(Long apiId, Long envId) {
        ApiEndpoint endpoint = endpointService.requireEndpoint(apiId);
        endpointService.getEndpoint(apiId);
        Environment environment = requireEnvironment(envId, endpoint.getProjectId());
        List<TestCase> cases = testCaseMapper.selectList(new LambdaQueryWrapper<TestCase>()
                .eq(TestCase::getApiId, apiId)
                .eq(TestCase::getEnabled, true)
                .orderByAsc(TestCase::getId));
        return execute("ENDPOINT", apiId, endpoint.getProjectId(), environment, cases);
    }

    public ExecutionResponse executeModule(Long moduleId, Long envId) {
        ApiModule module = moduleMapper.selectById(moduleId);
        if (module == null) throw new BusinessException(404, "Module not found");
        projectService.requireOwnedProject(module.getProjectId());
        Environment environment = requireEnvironment(envId, module.getProjectId());
        List<ApiEndpoint> endpoints = endpointMapper.selectList(new LambdaQueryWrapper<ApiEndpoint>()
                .eq(ApiEndpoint::getModuleId, moduleId).orderByAsc(ApiEndpoint::getId));
        List<Long> endpointIds = endpoints.stream().map(ApiEndpoint::getId).toList();
        List<TestCase> cases = endpointIds.isEmpty() ? List.of() : testCaseMapper.selectList(
                new LambdaQueryWrapper<TestCase>().in(TestCase::getApiId, endpointIds)
                        .eq(TestCase::getEnabled, true).orderByAsc(TestCase::getId));
        return execute("MODULE", moduleId, module.getProjectId(), environment, cases);
    }

    public ExecutionResponse executeProject(Long projectId, Long envId) {
        projectService.requireOwnedProject(projectId);
        Environment environment = requireEnvironment(envId, projectId);
        List<Long> endpointIds = endpointMapper.selectList(new LambdaQueryWrapper<ApiEndpoint>()
                .eq(ApiEndpoint::getProjectId, projectId)).stream().map(ApiEndpoint::getId).toList();
        List<TestCase> cases = endpointIds.isEmpty() ? List.of() : testCaseMapper.selectList(
                new LambdaQueryWrapper<TestCase>().in(TestCase::getApiId, endpointIds)
                        .eq(TestCase::getEnabled, true).orderByAsc(TestCase::getId));
        return execute("PROJECT", projectId, projectId, environment, cases);
    }

    private ExecutionResponse execute(String runType, Long targetId, Long projectId, Environment environment, List<TestCase> cases) {
        TestRun run = new TestRun();
        run.setProjectId(projectId);
        run.setEnvId(environment.getId());
        run.setRunType(runType);
        run.setTargetId(targetId);
        run.setStatus("RUNNING");
        run.setTotal(cases.size());
        run.setPassed(0);
        run.setFailed(0);
        run.setPassRate(BigDecimal.ZERO);
        run.setStartedAt(LocalDateTime.now());
        run.setCreatedBy(SecurityUtils.currentUserId());
        testRunMapper.insert(run);

        int passed = 0;
        for (TestCase testCase : cases) {
            if (executeOne(run.getId(), environment, testCase)) {
                passed++;
            }
        }
        int failed = cases.size() - passed;
        run.setPassed(passed);
        run.setFailed(failed);
        run.setPassRate(cases.isEmpty() ? BigDecimal.ZERO : BigDecimal.valueOf(passed * 100.0 / cases.size()).setScale(2, RoundingMode.HALF_UP));
        run.setStatus("FINISHED");
        run.setFinishedAt(LocalDateTime.now());
        testRunMapper.updateById(run);
        return ExecutionResponse.from(run);
    }

    private boolean executeOne(Long runId, Environment environment, TestCase testCase) {
        ApiEndpoint endpoint = endpointService.requireEndpoint(testCase.getApiId());
        Map<String, Object> variables = JsonUtils.parseObjectOrEmpty(environment.getVariablesJson());
        Map<String, Object> headers = new LinkedHashMap<>(JsonUtils.parseObjectOrEmpty(environment.getHeadersJson()));
        headers.putAll(JsonUtils.parseObjectOrEmpty(testCase.getRequestHeadersJson()));
        variableResolver.resolveMap(headers, variables);
        String body = variableResolver.resolve(testCase.getRequestBodyJson(), variables);
        String url = buildUrl(environment, endpoint.getPath(), testCase.getRequestParamsJson(), variables);
        HttpExecutionResult httpResult;
        try {
            httpResult = httpExecutionClient.execute(endpoint.getMethod(), url, headers, body);
        } catch (Exception ex) {
            saveResult(runId, testCase, endpoint, url, headers, body, 0, "", 0, false, ex.getMessage());
            return false;
        }
        AssertionEvaluation statusResult = assertionEvaluator.evaluate(
                "[{\"type\":\"STATUS_EQUALS\",\"expected\":" + testCase.getExpectedStatus() + "}]",
                httpResult.status(), httpResult.body(), httpResult.responseTimeMs());
        AssertionEvaluation rulesResult = statusResult.passed()
                ? assertionEvaluator.evaluate(testCase.getAssertRulesJson(), httpResult.status(), httpResult.body(), httpResult.responseTimeMs())
                : statusResult;
        saveResult(runId, testCase, endpoint, url, headers, body, httpResult.status(), httpResult.body(),
                httpResult.responseTimeMs(), rulesResult.passed(), rulesResult.failReason());
        return rulesResult.passed();
    }

    private String buildUrl(Environment environment, String path, String paramsJson, Map<String, Object> variables) {
        String baseUrl = environment.getBaseUrl().replaceAll("/+$", "");
        String resolvedPath = variableResolver.resolve(path, variables);
        String url = baseUrl + (resolvedPath.startsWith("/") ? resolvedPath : "/" + resolvedPath);
        Map<String, Object> params = variableResolver.resolveMap(new LinkedHashMap<>(JsonUtils.parseObjectOrEmpty(paramsJson)), variables);
        if (params.isEmpty()) {
            return url;
        }
        String query = params.entrySet().stream()
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .reduce((left, right) -> left + "&" + right)
                .orElse("");
        return url + (url.contains("?") ? "&" : "?") + query;
    }

    private void saveResult(Long runId, TestCase testCase, ApiEndpoint endpoint, String url, Map<String, Object> headers, String body,
                            int status, String responseBody, long responseTimeMs, boolean passed, String failReason) {
        TestResult result = new TestResult();
        result.setRunId(runId);
        result.setCaseId(testCase.getId());
        result.setApiId(testCase.getApiId());
        result.setRequestUrl(url);
        result.setRequestMethod(endpoint.getMethod());
        result.setRequestHeadersJson(JsonUtils.toJson(headers));
        result.setRequestBody(body);
        result.setResponseStatus(status);
        result.setResponseBody(responseBody);
        result.setResponseTimeMs(responseTimeMs);
        result.setAssertResult(passed ? "PASSED" : "FAILED");
        result.setFailReason(failReason);
        testResultMapper.insert(result);
    }

    private Environment requireEnvironment(Long envId, Long projectId) {
        Environment environment = environmentMapper.selectById(envId);
        if (environment == null) {
            throw new BusinessException(404, "Environment not found");
        }
        if (!environment.getProjectId().equals(projectId)) {
            throw new BusinessException(403, "Environment does not belong to endpoint project");
        }
        projectService.requireOwnedProject(environment.getProjectId());
        return environment;
    }
}
