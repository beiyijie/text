package com.apitestforge.modules.generation;

import com.apitestforge.modules.endpoint.ApiEndpoint;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AiCaseGenerator implements CaseGenerator {
    private final boolean enabled;

    public AiCaseGenerator(@Value("${apitestforge.ai.enabled:false}") boolean enabled) {
        this.enabled = enabled;
    }

    @Override
    public List<CaseDraft> generate(ApiEndpoint endpoint) {
        if (!enabled) {
            return List.of();
        }
        return List.of();
    }
}
