package com.apitestforge.modules.generation;

import com.apitestforge.modules.endpoint.EndpointService;
import com.apitestforge.modules.testcase.TestCaseResponse;
import com.apitestforge.modules.testcase.TestCaseService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CaseGenerationService {
    private final EndpointService endpointService;
    private final AiCaseGenerator aiCaseGenerator;
    private final RuleBasedCaseGenerator ruleBasedCaseGenerator;
    private final TestCaseService testCaseService;

    public CaseGenerationService(EndpointService endpointService, AiCaseGenerator aiCaseGenerator,
                                 RuleBasedCaseGenerator ruleBasedCaseGenerator, TestCaseService testCaseService) {
        this.endpointService = endpointService;
        this.aiCaseGenerator = aiCaseGenerator;
        this.ruleBasedCaseGenerator = ruleBasedCaseGenerator;
        this.testCaseService = testCaseService;
    }

    public CaseGenerationResponse generate(Long apiId) {
        var endpoint = endpointService.requireEndpoint(apiId);
        endpointService.getEndpoint(apiId);
        List<CaseDraft> aiDrafts = aiCaseGenerator.generate(endpoint);
        if (!aiDrafts.isEmpty()) {
            return new CaseGenerationResponse("AI", aiDrafts);
        }
        return new CaseGenerationResponse("RULE", ruleBasedCaseGenerator.generate(endpoint));
    }

    public List<TestCaseResponse> save(Long apiId, SaveGeneratedCasesRequest request) {
        return request.drafts().stream()
                .map(draft -> testCaseService.create(apiId, draft.toRequest()))
                .toList();
    }
}
