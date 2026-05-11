package com.apitestforge.modules.environment;

public record EnvironmentResponse(
        Long id,
        Long projectId,
        String name,
        String baseUrl,
        String headersJson,
        String variablesJson,
        Integer timeoutMs,
        String envType) {
    public static EnvironmentResponse from(Environment environment) {
        return new EnvironmentResponse(
                environment.getId(),
                environment.getProjectId(),
                environment.getName(),
                environment.getBaseUrl(),
                environment.getHeadersJson(),
                environment.getVariablesJson(),
                environment.getTimeoutMs(),
                environment.getEnvType());
    }
}
