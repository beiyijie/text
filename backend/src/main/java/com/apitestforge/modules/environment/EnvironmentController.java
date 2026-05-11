package com.apitestforge.modules.environment;

import com.apitestforge.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class EnvironmentController {
    private final EnvironmentService environmentService;

    public EnvironmentController(EnvironmentService environmentService) {
        this.environmentService = environmentService;
    }

    @GetMapping("/projects/{projectId}/environments")
    public ApiResponse<List<EnvironmentResponse>> list(@PathVariable Long projectId) {
        return ApiResponse.ok(environmentService.listByProject(projectId));
    }

    @PostMapping("/projects/{projectId}/environments")
    public ApiResponse<EnvironmentResponse> create(
            @PathVariable Long projectId,
            @Valid @RequestBody EnvironmentRequest request) {
        return ApiResponse.ok(environmentService.create(projectId, request));
    }

    @PutMapping("/environments/{envId}")
    public ApiResponse<EnvironmentResponse> update(@PathVariable Long envId, @Valid @RequestBody EnvironmentRequest request) {
        return ApiResponse.ok(environmentService.update(envId, request));
    }

    @DeleteMapping("/environments/{envId}")
    public ApiResponse<Void> delete(@PathVariable Long envId) {
        environmentService.delete(envId);
        return ApiResponse.ok();
    }
}
