package com.apitestforge.modules.testcase;

import com.apitestforge.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class TestCaseController {
    private final TestCaseService testCaseService;

    public TestCaseController(TestCaseService testCaseService) {
        this.testCaseService = testCaseService;
    }

    @GetMapping("/endpoints/{apiId}/cases")
    public ApiResponse<List<TestCaseResponse>> list(@PathVariable Long apiId) {
        return ApiResponse.ok(testCaseService.listByEndpoint(apiId));
    }

    @PostMapping("/endpoints/{apiId}/cases")
    public ApiResponse<TestCaseResponse> create(@PathVariable Long apiId, @Valid @RequestBody TestCaseRequest request) {
        return ApiResponse.ok(testCaseService.create(apiId, request));
    }

    @PutMapping("/cases/{caseId}")
    public ApiResponse<TestCaseResponse> update(@PathVariable Long caseId, @Valid @RequestBody TestCaseRequest request) {
        return ApiResponse.ok(testCaseService.update(caseId, request));
    }

    @PostMapping("/cases/{caseId}/copy")
    public ApiResponse<TestCaseResponse> copy(@PathVariable Long caseId) {
        return ApiResponse.ok(testCaseService.copy(caseId));
    }

    @PatchMapping("/cases/{caseId}/enabled")
    public ApiResponse<TestCaseResponse> enabled(@PathVariable Long caseId, @RequestParam boolean enabled) {
        return ApiResponse.ok(testCaseService.setEnabled(caseId, enabled));
    }

    @DeleteMapping("/cases/{caseId}")
    public ApiResponse<Void> delete(@PathVariable Long caseId) {
        testCaseService.delete(caseId);
        return ApiResponse.ok();
    }
}
