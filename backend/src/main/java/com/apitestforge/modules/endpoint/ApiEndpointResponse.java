package com.apitestforge.modules.endpoint;

public record ApiEndpointResponse(
        Long id,
        Long projectId,
        Long moduleId,
        String name,
        String method,
        String path,
        String description,
        String requestSchemaJson,
        String responseSchemaJson) {
    public static ApiEndpointResponse from(ApiEndpoint endpoint) {
        return new ApiEndpointResponse(
                endpoint.getId(),
                endpoint.getProjectId(),
                endpoint.getModuleId(),
                endpoint.getName(),
                endpoint.getMethod(),
                endpoint.getPath(),
                endpoint.getDescription(),
                endpoint.getRequestSchemaJson(),
                endpoint.getResponseSchemaJson());
    }
}
