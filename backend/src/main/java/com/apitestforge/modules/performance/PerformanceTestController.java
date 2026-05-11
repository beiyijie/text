package com.apitestforge.modules.performance;

import com.apitestforge.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class PerformanceTestController {
    private final PerformanceTestService performanceTestService;

    public PerformanceTestController(PerformanceTestService performanceTestService) {
        this.performanceTestService = performanceTestService;
    }

    @PostMapping("/endpoints/{apiId}/performance-tests")
    public ApiResponse<PerformanceTestResponse> runEndpoint(@PathVariable Long apiId, @Valid @RequestBody PerformanceTestRequest request) {
        return ApiResponse.ok(performanceTestService.runEndpoint(apiId, request));
    }

    @GetMapping("/endpoints/{apiId}/performance-tests")
    public ApiResponse<List<PerformanceTestResponse>> listEndpoint(@PathVariable Long apiId) {
        return ApiResponse.ok(performanceTestService.listByEndpoint(apiId));
    }

    @GetMapping("/performance-tests/{id}")
    public ApiResponse<PerformanceTestResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(performanceTestService.get(id));
    }
}
