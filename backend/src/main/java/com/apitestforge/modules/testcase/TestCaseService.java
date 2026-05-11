package com.apitestforge.modules.testcase;

import com.apitestforge.common.BusinessException;
import com.apitestforge.common.JsonUtils;
import com.apitestforge.modules.endpoint.EndpointService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
public class TestCaseService {
    private static final Set<String> CASE_TYPES = Set.of("POSITIVE", "NEGATIVE", "BOUNDARY", "AUTH", "SECURITY");
    private static final Set<String> PRIORITIES = Set.of("P0", "P1", "P2");
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final TestCaseMapper testCaseMapper;
    private final EndpointService endpointService;

    public TestCaseService(TestCaseMapper testCaseMapper, EndpointService endpointService) {
        this.testCaseMapper = testCaseMapper;
        this.endpointService = endpointService;
    }

    public List<TestCaseResponse> listByEndpoint(Long apiId) {
        endpointService.getEndpoint(apiId);
        return testCaseMapper.selectList(new LambdaQueryWrapper<TestCase>()
                        .eq(TestCase::getApiId, apiId)
                        .orderByDesc(TestCase::getId))
                .stream()
                .map(TestCaseResponse::from)
                .toList();
    }

    public TestCaseResponse create(Long apiId, TestCaseRequest request) {
        endpointService.getEndpoint(apiId);
        validate(request);
        TestCase testCase = new TestCase();
        apply(testCase, request);
        testCase.setApiId(apiId);
        testCaseMapper.insert(testCase);
        return TestCaseResponse.from(testCase);
    }

    public TestCaseResponse update(Long caseId, TestCaseRequest request) {
        TestCase testCase = requireCase(caseId);
        endpointService.getEndpoint(testCase.getApiId());
        validate(request);
        apply(testCase, request);
        testCaseMapper.updateById(testCase);
        return TestCaseResponse.from(testCase);
    }

    public TestCaseResponse copy(Long caseId) {
        TestCase source = requireCase(caseId);
        endpointService.getEndpoint(source.getApiId());
        TestCase copy = new TestCase();
        copy.setApiId(source.getApiId());
        copy.setName(source.getName() + " Copy");
        copy.setCaseType(source.getCaseType());
        copy.setPriority(source.getPriority());
        copy.setEnabled(source.getEnabled());
        copy.setRequestHeadersJson(source.getRequestHeadersJson());
        copy.setRequestParamsJson(source.getRequestParamsJson());
        copy.setRequestBodyJson(source.getRequestBodyJson());
        copy.setExpectedStatus(source.getExpectedStatus());
        copy.setAssertRulesJson(source.getAssertRulesJson());
        copy.setDescription(source.getDescription());
        testCaseMapper.insert(copy);
        return TestCaseResponse.from(copy);
    }

    public TestCaseResponse setEnabled(Long caseId, boolean enabled) {
        TestCase testCase = requireCase(caseId);
        endpointService.getEndpoint(testCase.getApiId());
        testCase.setEnabled(enabled);
        testCaseMapper.updateById(testCase);
        return TestCaseResponse.from(testCase);
    }

    public void delete(Long caseId) {
        TestCase testCase = requireCase(caseId);
        endpointService.getEndpoint(testCase.getApiId());
        testCaseMapper.deleteById(caseId);
    }

    public TestCase requireCase(Long caseId) {
        TestCase testCase = testCaseMapper.selectById(caseId);
        if (testCase == null) {
            throw new BusinessException(404, "Test case not found");
        }
        return testCase;
    }

    private void apply(TestCase testCase, TestCaseRequest request) {
        testCase.setName(request.name());
        testCase.setCaseType(request.caseType());
        testCase.setPriority(request.priority());
        testCase.setEnabled(request.enabled() == null || request.enabled());
        testCase.setRequestHeadersJson(defaultObject(request.requestHeadersJson()));
        testCase.setRequestParamsJson(defaultObject(request.requestParamsJson()));
        testCase.setRequestBodyJson(defaultObject(request.requestBodyJson()));
        testCase.setExpectedStatus(request.expectedStatus());
        testCase.setAssertRulesJson(defaultArray(request.assertRulesJson()));
        testCase.setDescription(request.description());
    }

    private void validate(TestCaseRequest request) {
        if (!CASE_TYPES.contains(request.caseType())) {
            throw new BusinessException(400, "Invalid case type");
        }
        if (!PRIORITIES.contains(request.priority())) {
            throw new BusinessException(400, "Invalid priority");
        }
        JsonUtils.parseObjectOrEmpty(request.requestHeadersJson());
        JsonUtils.parseObjectOrEmpty(request.requestParamsJson());
        JsonUtils.parseObjectOrEmpty(request.requestBodyJson());
        try {
            MAPPER.readValue(defaultArray(request.assertRulesJson()), List.class);
        } catch (JsonProcessingException ex) {
            throw new BusinessException(400, "Invalid assertion rules");
        }
    }

    private String defaultObject(String value) {
        return value == null || value.isBlank() ? "{}" : value;
    }

    private String defaultArray(String value) {
        return value == null || value.isBlank() ? "[]" : value;
    }
}
