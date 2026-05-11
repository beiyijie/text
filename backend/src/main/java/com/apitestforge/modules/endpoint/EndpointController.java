package com.apitestforge.modules.endpoint;

import com.apitestforge.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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
public class EndpointController {
    private final EndpointService endpointService;

    public EndpointController(EndpointService endpointService) {
        this.endpointService = endpointService;
    }

    @GetMapping("/projects/{projectId}/modules")
    public ApiResponse<List<ApiModuleResponse>> modules(@PathVariable Long projectId) {
        return ApiResponse.ok(endpointService.listModules(projectId));
    }

    @PostMapping("/projects/{projectId}/modules")
    public ApiResponse<ApiModuleResponse> createModule(@PathVariable Long projectId, @Valid @RequestBody ApiModuleRequest request) {
        return ApiResponse.ok(endpointService.createModule(projectId, request));
    }

    @PutMapping("/modules/{moduleId}")
    public ApiResponse<ApiModuleResponse> updateModule(@PathVariable Long moduleId, @Valid @RequestBody ApiModuleRequest request) {
        return ApiResponse.ok(endpointService.updateModule(moduleId, request));
    }

    @DeleteMapping("/modules/{moduleId}")
    public ApiResponse<Void> deleteModule(@PathVariable Long moduleId) {
        endpointService.deleteModule(moduleId);
        return ApiResponse.ok();
    }

    @GetMapping("/projects/{projectId}/endpoints")
    public ApiResponse<List<ApiEndpointResponse>> endpoints(
            @PathVariable Long projectId,
            @RequestParam(required = false) Long moduleId,
            @RequestParam(required = false) String method,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(endpointService.listEndpoints(projectId, moduleId, method, keyword));
    }

    @GetMapping("/endpoints/{apiId}")
    public ApiResponse<ApiEndpointResponse> endpoint(@PathVariable Long apiId) {
        return ApiResponse.ok(endpointService.getEndpoint(apiId));
    }

    @PutMapping("/endpoints/{apiId}")
    public ApiResponse<ApiEndpointResponse> updateEndpoint(
            @PathVariable Long apiId,
            @RequestBody ApiEndpointResponse request) {
        return ApiResponse.ok(endpointService.updateEndpoint(apiId, request));
    }
}
