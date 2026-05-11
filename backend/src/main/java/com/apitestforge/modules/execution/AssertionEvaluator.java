package com.apitestforge.modules.execution;

import com.apitestforge.common.BusinessException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.PathNotFoundException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@Component
public class AssertionEvaluator {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<List<Map<String, Object>>> RULE_TYPE = new TypeReference<>() {
    };

    public AssertionEvaluation evaluate(String rulesJson, int responseStatus, String responseBody, long responseTimeMs) {
        for (Map<String, Object> rule : readRules(rulesJson)) {
            AssertionEvaluation result = evaluateRule(rule, responseStatus, responseBody, responseTimeMs);
            if (!result.passed()) {
                return result;
            }
        }
        return AssertionEvaluation.success();
    }

    private AssertionEvaluation evaluateRule(Map<String, Object> rule, int responseStatus, String responseBody, long responseTimeMs) {
        String type = Objects.toString(rule.get("type"), "");
        return switch (type) {
            case "STATUS_EQUALS" -> compareNumber("Status", responseStatus, rule.get("expected"));
            case "JSON_PATH_EXISTS" -> jsonPathExists(responseBody, Objects.toString(rule.get("path"), ""));
            case "JSON_PATH_EQUALS" -> jsonPathEquals(responseBody, Objects.toString(rule.get("path"), ""), rule.get("expected"));
            case "RESPONSE_TIME_LT" -> lessThanResponseTime(responseTimeMs, rule.get("expected"));
            default -> AssertionEvaluation.failed("Unsupported assertion type: " + type);
        };
    }

    private AssertionEvaluation compareNumber(String label, int actual, Object expectedValue) {
        int expected = toInt(expectedValue);
        if (actual == expected) {
            return AssertionEvaluation.success();
        }
        return AssertionEvaluation.failed(label + " expected " + expected + " but was " + actual);
    }

    private AssertionEvaluation jsonPathExists(String body, String path) {
        try {
            JsonPath.read(body == null ? "" : body, path);
            return AssertionEvaluation.success();
        } catch (PathNotFoundException ex) {
            return AssertionEvaluation.failed("JSON path not found: " + path);
        } catch (Exception ex) {
            return AssertionEvaluation.failed("JSON path assertion failed: " + path);
        }
    }

    private AssertionEvaluation jsonPathEquals(String body, String path, Object expected) {
        try {
            Object actual = JsonPath.read(body == null ? "" : body, path);
            if (Objects.equals(String.valueOf(actual), String.valueOf(expected))) {
                return AssertionEvaluation.success();
            }
            return AssertionEvaluation.failed("JSON path " + path + " expected " + expected + " but was " + actual);
        } catch (Exception ex) {
            return AssertionEvaluation.failed("JSON path assertion failed: " + path);
        }
    }

    private AssertionEvaluation lessThanResponseTime(long responseTimeMs, Object expectedValue) {
        int expected = toInt(expectedValue);
        if (responseTimeMs < expected) {
            return AssertionEvaluation.success();
        }
        return AssertionEvaluation.failed("Response time expected < " + expected + "ms but was " + responseTimeMs + "ms");
    }

    private List<Map<String, Object>> readRules(String rulesJson) {
        if (rulesJson == null || rulesJson.isBlank()) {
            return List.of();
        }
        try {
            return MAPPER.readValue(rulesJson, RULE_TYPE);
        } catch (Exception ex) {
            throw new BusinessException(400, "Invalid assertion rules");
        }
    }

    private int toInt(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        return Integer.parseInt(String.valueOf(value));
    }
}
