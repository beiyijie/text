package com.apitestforge.modules.execution;

import com.apitestforge.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ExecutionController {
    private final ExecutionService executionService;

    public ExecutionController(ExecutionService executionService) {
        this.executionService = executionService;
    }

    @PostMapping("/cases/{caseId}/execute")
    public ApiResponse<ExecutionResponse> executeCase(@PathVariable Long caseId, @Valid @RequestBody ExecutionRequest request) {
        return ApiResponse.ok(executionService.executeCase(caseId, request.envId()));
    }

    @PostMapping("/endpoints/{apiId}/execute")
    public ApiResponse<ExecutionResponse> executeEndpoint(@PathVariable Long apiId, @Valid @RequestBody ExecutionRequest request) {
        return ApiResponse.ok(executionService.executeEndpoint(apiId, request.envId()));
    }

    @PostMapping("/modules/{moduleId}/execute")
    public ApiResponse<ExecutionResponse> executeModule(@PathVariable Long moduleId, @Valid @RequestBody ExecutionRequest request) {
        return ApiResponse.ok(executionService.executeModule(moduleId, request.envId()));
    }

    @PostMapping("/projects/{projectId}/execute")
    public ApiResponse<ExecutionResponse> executeProject(@PathVariable Long projectId, @Valid @RequestBody ExecutionRequest request) {
        return ApiResponse.ok(executionService.executeProject(projectId, request.envId()));
    }
}
