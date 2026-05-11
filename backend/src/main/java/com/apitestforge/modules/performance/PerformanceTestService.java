package com.apitestforge.modules.performance;

import com.apitestforge.common.BusinessException;
import com.apitestforge.common.JsonUtils;
import com.apitestforge.modules.auth.SecurityUtils;
import com.apitestforge.modules.endpoint.ApiEndpoint;
import com.apitestforge.modules.endpoint.EndpointService;
import com.apitestforge.modules.environment.Environment;
import com.apitestforge.modules.environment.EnvironmentMapper;
import com.apitestforge.modules.execution.HttpExecutionClient;
import com.apitestforge.modules.execution.HttpExecutionResult;
import com.apitestforge.modules.execution.VariableResolver;
import com.apitestforge.modules.project.ProjectService;
import com.apitestforge.modules.testcase.TestCase;
import com.apitestforge.modules.testcase.TestCaseMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

@Service
public class PerformanceTestService {
    private static final int MAX_ERROR_TYPES = 20;

    private final EndpointService endpointService;
    private final ProjectService projectService;
    private final EnvironmentMapper environmentMapper;
    private final TestCaseMapper testCaseMapper;
    private final PerformanceTestMapper performanceTestMapper;
    private final PerformanceTestErrorMapper performanceTestErrorMapper;
    private final VariableResolver variableResolver;
    private final HttpExecutionClient httpExecutionClient;

    public PerformanceTestService(EndpointService endpointService, ProjectService projectService,
                                  EnvironmentMapper environmentMapper, TestCaseMapper testCaseMapper,
                                  PerformanceTestMapper performanceTestMapper,
                                  PerformanceTestErrorMapper performanceTestErrorMapper,
                                  VariableResolver variableResolver, HttpExecutionClient httpExecutionClient) {
        this.endpointService = endpointService;
        this.projectService = projectService;
        this.environmentMapper = environmentMapper;
        this.testCaseMapper = testCaseMapper;
        this.performanceTestMapper = performanceTestMapper;
        this.performanceTestErrorMapper = performanceTestErrorMapper;
        this.variableResolver = variableResolver;
        this.httpExecutionClient = httpExecutionClient;
    }

    public PerformanceTestResponse runEndpoint(Long apiId, PerformanceTestRequest request) {
        ApiEndpoint endpoint = endpointService.requireEndpoint(apiId);
        projectService.requireOwnedProject(endpoint.getProjectId());
        Environment environment = requireEnvironment(request.envId(), endpoint.getProjectId());
        TestCase testCase = request.caseId() == null ? null : requireCase(request.caseId(), apiId);

        PerformanceTest test = createRunningTest(endpoint, environment, testCase, request);
        Instant started = Instant.now();
        LocalDateTime startedAt = LocalDateTime.now();
        List<PerformanceSample> samples = runLoad(endpoint, environment, testCase, request);
        long elapsedMs = Duration.between(started, Instant.now()).toMillis();
        PerformanceMetrics metrics = PerformanceMetrics.from(samples, elapsedMs);

        test.setStatus("FINISHED");
        test.setTotalRequests(metrics.totalRequests());
        test.setSuccessRequests(metrics.successRequests());
        test.setFailedRequests(metrics.failedRequests());
        test.setQps(metrics.qps());
        test.setAvgResponseTimeMs(metrics.avgResponseTimeMs());
        test.setMinResponseTimeMs(metrics.minResponseTimeMs());
        test.setMaxResponseTimeMs(metrics.maxResponseTimeMs());
        test.setP95ResponseTimeMs(metrics.p95ResponseTimeMs());
        test.setStartedAt(startedAt);
        test.setFinishedAt(LocalDateTime.now());
        performanceTestMapper.updateById(test);
        saveErrors(test.getId(), samples);
        return get(test.getId());
    }

    public PerformanceTestResponse get(Long id) {
        PerformanceTest test = performanceTestMapper.selectById(id);
        if (test == null) {
            throw new BusinessException(404, "Performance test not found");
        }
        projectService.requireOwnedProject(test.getProjectId());
        return PerformanceTestResponse.from(test, listErrors(id));
    }

    public List<PerformanceTestResponse> listByEndpoint(Long apiId) {
        ApiEndpoint endpoint = endpointService.requireEndpoint(apiId);
        projectService.requireOwnedProject(endpoint.getProjectId());
        return performanceTestMapper.selectList(new LambdaQueryWrapper<PerformanceTest>()
                        .eq(PerformanceTest::getApiId, apiId)
                        .orderByDesc(PerformanceTest::getId)
                        .last("LIMIT 20"))
                .stream()
                .map(test -> PerformanceTestResponse.from(test, listErrors(test.getId())))
                .toList();
    }

    private PerformanceTest createRunningTest(ApiEndpoint endpoint, Environment environment, TestCase testCase, PerformanceTestRequest request) {
        PerformanceTest test = new PerformanceTest();
        test.setProjectId(endpoint.getProjectId());
        test.setApiId(endpoint.getId());
        test.setEnvId(environment.getId());
        test.setCaseId(testCase == null ? null : testCase.getId());
        test.setStatus("RUNNING");
        test.setConcurrency(request.concurrency());
        test.setDurationSeconds(request.durationSeconds());
        test.setTotalRequests(0);
        test.setSuccessRequests(0);
        test.setFailedRequests(0);
        test.setCreatedBy(SecurityUtils.currentUserId());
        performanceTestMapper.insert(test);
        return test;
    }

    private List<PerformanceSample> runLoad(ApiEndpoint endpoint, Environment environment, TestCase testCase, PerformanceTestRequest request) {
        Instant endAt = Instant.now().plusSeconds(request.durationSeconds());
        ConcurrentLinkedQueue<PerformanceSample> samples = new ConcurrentLinkedQueue<>();
        ExecutorService executor = Executors.newFixedThreadPool(request.concurrency());
        List<Callable<Void>> workers = new ArrayList<>();
        for (int i = 0; i < request.concurrency(); i++) {
            workers.add(() -> {
                while (Instant.now().isBefore(endAt)) {
                    samples.add(executeOnce(endpoint, environment, testCase));
                }
                return null;
            });
        }
        try {
            List<Future<Void>> futures = executor.invokeAll(workers);
            for (Future<Void> future : futures) {
                future.get();
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new BusinessException(500, "Performance test interrupted");
        } catch (Exception ex) {
            throw new BusinessException(500, "Performance test failed");
        } finally {
            executor.shutdownNow();
        }
        return List.copyOf(samples);
    }

    private PerformanceSample executeOnce(ApiEndpoint endpoint, Environment environment, TestCase testCase) {
        Map<String, Object> variables = JsonUtils.parseObjectOrEmpty(environment.getVariablesJson());
        Map<String, Object> headers = new LinkedHashMap<>(JsonUtils.parseObjectOrEmpty(environment.getHeadersJson()));
        String paramsJson = "{}";
        String body = "{}";
        if (testCase != null) {
            headers.putAll(JsonUtils.parseObjectOrEmpty(testCase.getRequestHeadersJson()));
            paramsJson = testCase.getRequestParamsJson();
            body = variableResolver.resolve(testCase.getRequestBodyJson(), variables);
        }
        variableResolver.resolveMap(headers, variables);
        String url = buildUrl(environment, endpoint.getPath(), paramsJson, variables);
        try {
            HttpExecutionResult result = httpExecutionClient.execute(endpoint.getMethod(), url, headers, body);
            boolean success = result.status() >= 200 && result.status() < 400;
            String error = success ? "" : "HTTP " + result.status();
            return new PerformanceSample(success, result.responseTimeMs(), error);
        } catch (Exception ex) {
            return new PerformanceSample(false, 0, ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage());
        }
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

    private Environment requireEnvironment(Long envId, Long projectId) {
        Environment environment = environmentMapper.selectById(envId);
        if (environment == null) {
            throw new BusinessException(404, "Environment not found");
        }
        if (!environment.getProjectId().equals(projectId)) {
            throw new BusinessException(403, "Environment does not belong to endpoint project");
        }
        return environment;
    }

    private TestCase requireCase(Long caseId, Long apiId) {
        TestCase testCase = testCaseMapper.selectById(caseId);
        if (testCase == null || !testCase.getApiId().equals(apiId)) {
            throw new BusinessException(404, "Test case not found");
        }
        return testCase;
    }

    private void saveErrors(Long performanceTestId, List<PerformanceSample> samples) {
        samples.stream()
                .filter(sample -> !sample.success())
                .collect(Collectors.groupingBy(sample -> abbreviate(sample.errorMessage(), 2048), Collectors.summingInt(sample -> 1)))
                .entrySet()
                .stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(MAX_ERROR_TYPES)
                .forEach(entry -> {
                    PerformanceTestError error = new PerformanceTestError();
                    error.setPerformanceTestId(performanceTestId);
                    error.setErrorMessage(entry.getKey());
                    error.setCount(entry.getValue());
                    performanceTestErrorMapper.insert(error);
                });
    }

    private List<PerformanceTestError> listErrors(Long performanceTestId) {
        return performanceTestErrorMapper.selectList(new LambdaQueryWrapper<PerformanceTestError>()
                .eq(PerformanceTestError::getPerformanceTestId, performanceTestId)
                .orderByDesc(PerformanceTestError::getCount));
    }

    private String abbreviate(String value, int maxLength) {
        if (value == null || value.isBlank()) {
            return "Unknown error";
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
