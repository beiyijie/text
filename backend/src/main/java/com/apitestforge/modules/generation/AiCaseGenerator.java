package com.apitestforge.modules.generation;

import com.apitestforge.modules.ai.AiConfig;
import com.apitestforge.modules.ai.AiConfigService;
import com.apitestforge.modules.endpoint.ApiEndpoint;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component
public class AiCaseGenerator implements CaseGenerator {
    private static final Logger log = LoggerFactory.getLogger(AiCaseGenerator.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<List<CaseDraft>> DRAFT_LIST_TYPE = new TypeReference<>() {
    };

    private final AiConfigService aiConfigService;
    private final RestClient restClient;

    public AiCaseGenerator(AiConfigService aiConfigService) {
        this.aiConfigService = aiConfigService;
        this.restClient = RestClient.builder().build();
    }

    @Override
    public List<CaseDraft> generate(ApiEndpoint endpoint) {
        AiConfig config = aiConfigService.getConfig();
        if (!Boolean.TRUE.equals(config.getEnabled())) {
            log.info("AI case generation skipped: AI config disabled, endpointId={}", endpoint.getId());
            return List.of();
        }
        try {
            aiConfigService.validateEnabledConfig(config);
            String url = chatCompletionsUrl(config.getBaseUrl());
            log.info("AI case generation request started: endpointId={}, method={}, path={}, provider={}, model={}, url={}",
                    endpoint.getId(), endpoint.getMethod(), endpoint.getPath(), config.getProvider(), config.getModel(), url);
            String response = restClient.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(headers -> headers.setBearerAuth(config.getApiKey()))
                    .body(buildOpenAiRequest(config, endpoint))
                    .retrieve()
                    .body(String.class);
            List<CaseDraft> drafts = parseDrafts(response);
            log.info("AI case generation response parsed: endpointId={}, draftCount={}, responseChars={}",
                    endpoint.getId(), drafts.size(), response == null ? 0 : response.length());
            return drafts;
        } catch (RestClientResponseException ex) {
            log.warn("AI case generation provider error: endpointId={}, status={}, body={}",
                    endpoint.getId(), ex.getStatusCode(), abbreviate(ex.getResponseBodyAsString(), 1000), ex);
            return List.of();
        } catch (Exception ex) {
            log.warn("AI case generation failed: endpointId={}, message={}", endpoint.getId(), ex.getMessage(), ex);
            return List.of();
        }
    }

    List<CaseDraft> parseDrafts(String response) {
        if (response == null || response.isBlank()) {
            return List.of();
        }
        try {
            JsonNode root = MAPPER.readTree(response);
            JsonNode drafts = root.isArray() ? root : root.path("drafts");
            if (!drafts.isArray()) {
                String content = root.path("choices").path(0).path("message").path("content").asText("");
                if (!content.isBlank()) {
                    JsonNode contentRoot = MAPPER.readTree(stripCodeFence(content));
                    drafts = contentRoot.isArray() ? contentRoot : contentRoot.path("drafts");
                }
            }
            if (!drafts.isArray()) {
                log.warn("AI case generation parse failed: drafts field is not an array");
                return List.of();
            }
            List<CaseDraft> parsed = MAPPER.convertValue(drafts, DRAFT_LIST_TYPE).stream()
                    .filter(this::validDraft)
                    .toList();
            if (parsed.isEmpty()) {
                log.warn("AI case generation parse produced no valid drafts");
            }
            return parsed;
        } catch (Exception ex) {
            log.warn("AI case generation parse exception: {}", ex.getMessage(), ex);
            return List.of();
        }
    }

    private boolean validDraft(CaseDraft draft) {
        return draft.name() != null && !draft.name().isBlank()
                && draft.caseType() != null && !draft.caseType().isBlank()
                && draft.priority() != null && !draft.priority().isBlank()
                && draft.expectedStatus() != null;
    }

    private String chatCompletionsUrl(String baseUrl) {
        String trimmed = baseUrl.replaceAll("/+$", "");
        if (trimmed.endsWith("/chat/completions")) {
            return trimmed;
        }
        return trimmed + "/chat/completions";
    }

    private Map<String, Object> buildOpenAiRequest(AiConfig config, ApiEndpoint endpoint) {
        return Map.of(
                "model", config.getModel(),
                "temperature", 0.2,
                "messages", List.of(
                        Map.of("role", "system", "content", """
                                你是接口测试用例生成助手。只返回 JSON，不要解释。
                                JSON 格式必须是 {"drafts":[...]}。
                                每个 drafts 元素必须包含 name, caseType, priority, requestHeadersJson, requestParamsJson, requestBodyJson, expectedStatus, assertRulesJson, description。
                                caseType 只能是 POSITIVE, NEGATIVE, BOUNDARY, AUTH, SECURITY。
                                priority 只能是 P0, P1, P2。
                                requestHeadersJson/requestParamsJson/requestBodyJson 必须是 JSON 对象字符串，assertRulesJson 必须是 JSON 数组字符串。
                                """),
                        Map.of("role", "user", "content", MAPPER.valueToTree(Map.of(
                                "name", endpoint.getName(),
                                "method", endpoint.getMethod(),
                                "path", endpoint.getPath(),
                                "description", endpoint.getDescription() == null ? "" : endpoint.getDescription(),
                                "requestSchemaJson", endpoint.getRequestSchemaJson() == null ? "{}" : endpoint.getRequestSchemaJson(),
                                "responseSchemaJson", endpoint.getResponseSchemaJson() == null ? "{}" : endpoint.getResponseSchemaJson()
                        )).toString())
                )
        );
    }

    private String stripCodeFence(String content) {
        String trimmed = content.trim();
        if (trimmed.startsWith("```")) {
            trimmed = trimmed.replaceFirst("^```[a-zA-Z]*\\s*", "");
            trimmed = trimmed.replaceFirst("\\s*```$", "");
        }
        return trimmed.trim();
    }

    private String abbreviate(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        if (value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength) + "...";
    }
}
