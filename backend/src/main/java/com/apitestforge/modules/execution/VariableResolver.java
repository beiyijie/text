package com.apitestforge.modules.execution;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class VariableResolver {
    private static final Pattern VARIABLE_PATTERN = Pattern.compile("\\{\\{\\s*([A-Za-z0-9_.-]+)\\s*}}");

    public String resolve(String value, Map<String, Object> variables) {
        if (value == null || value.isBlank()) {
            return value;
        }
        Matcher matcher = VARIABLE_PATTERN.matcher(value);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            Object replacement = variables.getOrDefault(matcher.group(1), matcher.group(0));
            matcher.appendReplacement(result, Matcher.quoteReplacement(String.valueOf(replacement)));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    public Map<String, Object> resolveMap(Map<String, Object> values, Map<String, Object> variables) {
        values.replaceAll((key, value) -> value instanceof String text ? resolve(text, variables) : value);
        return values;
    }
}
