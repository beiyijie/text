package com.apitestforge.modules.generation;

import com.apitestforge.modules.endpoint.EndpointService;
import com.apitestforge.modules.testcase.TestCaseResponse;
import com.apitestforge.modules.testcase.TestCaseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CaseGenerationService {
    private static final Logger log = LoggerFactory.getLogger(CaseGenerationService.class);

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
            log.info("Case generation completed by AI: apiId={}, draftCount={}", apiId, aiDrafts.size());
            return new CaseGenerationResponse("AI", aiDrafts);
        }
        List<CaseDraft> ruleDrafts = ruleBasedCaseGenerator.generate(endpoint);
        log.info("Case generation completed by rule fallback: apiId={}, draftCount={}", apiId, ruleDrafts.size());
        return new CaseGenerationResponse("RULE", ruleDrafts);
    }

    public List<TestCaseResponse> save(Long apiId, SaveGeneratedCasesRequest request) {
        log.info("Saving generated cases: apiId={}, draftCount={}", apiId, request.drafts().size());
        return request.drafts().stream()
                .map(draft -> testCaseService.create(apiId, draft.toRequest()))
                .toList();
    }
}
