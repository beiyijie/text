package com.apitestforge.modules.ai;

import jakarta.validation.constraints.NotBlank;

public record AiConfigRequest(
        Boolean enabled,
        @NotBlank String provider,
        String baseUrl,
        String apiKey,
        String model
) {
}
