package com.apitestforge.modules.generation;

import com.apitestforge.modules.endpoint.ApiEndpoint;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@Component
public class RuleBasedCaseGenerator implements CaseGenerator {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    public List<CaseDraft> generate(ApiEndpoint endpoint) {
        List<CaseDraft> drafts = new ArrayList<>();
        JsonNode schema = parse(endpoint.getRequestSchemaJson());
        String sampleBody = sampleBody(schema, false);
        drafts.add(new CaseDraft(
                endpoint.getName() + " 正常请求",
                "POSITIVE",
                "P0",
                "{}",
                "{}",
                sampleBody,
                200,
                "[{\"type\":\"STATUS_EQUALS\",\"expected\":200}]",
                "规则模板生成的正向用例"));
        String firstRequired = firstRequired(schema);
        if (firstRequired != null) {
            drafts.add(new CaseDraft(
                    endpoint.getName() + " 缺少必填字段 " + firstRequired,
                    "NEGATIVE",
                    "P1",
                    "{}",
                    "{}",
                    "{}",
                    400,
                    "[{\"type\":\"STATUS_EQUALS\",\"expected\":400}]",
                    "验证缺少必填字段时接口返回错误"));
        }
        String typedField = firstTypedField(schema);
        if (typedField != null) {
            drafts.add(new CaseDraft(
                    endpoint.getName() + " 字段类型错误",
                    "BOUNDARY",
                    "P1",
                    "{}",
                    "{}",
                    "{\"" + typedField + "\":{}}",
                    400,
                    "[{\"type\":\"STATUS_EQUALS\",\"expected\":400}]",
                    "验证字段类型不匹配时接口返回错误"));
        }
        drafts.add(new CaseDraft(
                endpoint.getName() + " 缺少认证",
                "AUTH",
                "P1",
                "{}",
                "{}",
                sampleBody,
                401,
                "[{\"type\":\"STATUS_EQUALS\",\"expected\":401}]",
                "验证未携带认证信息时接口拒绝访问"));
        return drafts;
    }

    private JsonNode parse(String json) {
        try {
            return json == null || json.isBlank() ? MAPPER.createObjectNode() : MAPPER.readTree(json);
        } catch (Exception ex) {
            return MAPPER.createObjectNode();
        }
    }

    private String sampleBody(JsonNode schema, boolean invalid) {
        JsonNode properties = schema.path("properties");
        if (!properties.isObject()) {
            return "{}";
        }
        StringBuilder body = new StringBuilder("{");
        Iterator<String> names = properties.fieldNames();
        boolean first = true;
        while (names.hasNext()) {
            String name = names.next();
            if (!first) {
                body.append(",");
            }
            body.append("\"").append(name).append("\":").append(sampleValue(properties.path(name).path("type").asText(), invalid));
            first = false;
        }
        body.append("}");
        return body.toString();
    }

    private String sampleValue(String type, boolean invalid) {
        if (invalid) {
            return "{}";
        }
        return switch (type) {
            case "integer", "number" -> "1";
            case "boolean" -> "true";
            default -> "\"demo\"";
        };
    }

    private String firstRequired(JsonNode schema) {
        JsonNode required = schema.path("required");
        return required.isArray() && !required.isEmpty() ? required.get(0).asText() : null;
    }

    private String firstTypedField(JsonNode schema) {
        JsonNode properties = schema.path("properties");
        if (!properties.isObject()) {
            return null;
        }
        Iterator<String> names = properties.fieldNames();
        return names.hasNext() ? names.next() : null;
    }
}
