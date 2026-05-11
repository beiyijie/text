package com.apitestforge.modules.environment;

import jakarta.validation.constraints.NotBlank;

public record EnvironmentRequest(
        @NotBlank String name,
        @NotBlank String baseUrl,
        String headersJson,
        String variablesJson,
        Integer timeoutMs,
        String envType) {
}
