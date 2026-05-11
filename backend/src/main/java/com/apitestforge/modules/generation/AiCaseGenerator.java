package com.apitestforge.modules.generation;

import com.apitestforge.modules.endpoint.ApiEndpoint;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component
public class AiCaseGenerator implements CaseGenerator {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<List<CaseDraft>> DRAFT_LIST_TYPE = new TypeReference<>() {
    };

    private final boolean enabled;
    private final String endpoint;
    private final String apiKey;
    private final RestClient restClient;

    public AiCaseGenerator(@Value("${apitestforge.ai.enabled:false}") boolean enabled,
                           @Value("${apitestforge.ai.endpoint:}") String endpoint,
                           @Value("${apitestforge.ai.api-key:}") String apiKey) {
        this.enabled = enabled;
        this.endpoint = endpoint;
        this.apiKey = apiKey;
        this.restClient = RestClient.builder().build();
    }

    @Override
    public List<CaseDraft> generate(ApiEndpoint endpoint) {
        if (!enabled || this.endpoint == null || this.endpoint.isBlank()) {
            return List.of();
        }
        try {
            String response = restClient.post()
                    .uri(this.endpoint)
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(headers -> {
                        if (apiKey != null && !apiKey.isBlank()) {
                            headers.setBearerAuth(apiKey);
                        }
                    })
                    .body(Map.of(
                            "name", endpoint.getName(),
                            "method", endpoint.getMethod(),
                            "path", endpoint.getPath(),
                            "description", endpoint.getDescription() == null ? "" : endpoint.getDescription(),
                            "requestSchemaJson", endpoint.getRequestSchemaJson() == null ? "{}" : endpoint.getRequestSchemaJson(),
                            "responseSchemaJson", endpoint.getResponseSchemaJson() == null ? "{}" : endpoint.getResponseSchemaJson()
                    ))
                    .retrieve()
                    .body(String.class);
            return parseDrafts(response);
        } catch (Exception ex) {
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
                return List.of();
            }
            return MAPPER.convertValue(drafts, DRAFT_LIST_TYPE).stream()
                    .filter(this::validDraft)
                    .toList();
        } catch (Exception ex) {
            return List.of();
        }
    }

    private boolean validDraft(CaseDraft draft) {
        return draft.name() != null && !draft.name().isBlank()
                && draft.caseType() != null && !draft.caseType().isBlank()
                && draft.priority() != null && !draft.priority().isBlank()
                && draft.expectedStatus() != null;
    }
}
