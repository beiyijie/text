package com.apitestforge.modules.generation;

import com.apitestforge.common.ApiResponse;
import com.apitestforge.modules.testcase.TestCaseResponse;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/endpoints/{apiId}/case-generations")
public class CaseGenerationController {
    private final CaseGenerationService caseGenerationService;

    public CaseGenerationController(CaseGenerationService caseGenerationService) {
        this.caseGenerationService = caseGenerationService;
    }

    @PostMapping
    public ApiResponse<CaseGenerationResponse> generate(@PathVariable Long apiId) {
        return ApiResponse.ok(caseGenerationService.generate(apiId));
    }

    @PostMapping("/save")
    public ApiResponse<List<TestCaseResponse>> save(@PathVariable Long apiId, @RequestBody SaveGeneratedCasesRequest request) {
        return ApiResponse.ok(caseGenerationService.save(apiId, request));
    }
}
