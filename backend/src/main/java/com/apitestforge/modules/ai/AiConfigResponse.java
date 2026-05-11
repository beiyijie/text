package com.apitestforge.modules.ai;

public record AiConfigResponse(
        Long id,
        Boolean enabled,
        String provider,
        String baseUrl,
        Boolean hasApiKey,
        String model
) {
    public static AiConfigResponse from(AiConfig config) {
        return new AiConfigResponse(
                config.getId(),
                config.getEnabled(),
                config.getProvider(),
                config.getBaseUrl(),
                config.getApiKey() != null && !config.getApiKey().isBlank(),
                config.getModel()
        );
    }
}
