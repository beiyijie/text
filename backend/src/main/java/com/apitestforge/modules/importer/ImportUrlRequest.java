package com.apitestforge.modules.importer;

import jakarta.validation.constraints.NotBlank;

public record ImportUrlRequest(@NotBlank String name, @NotBlank String url, String headersJson) {
}
