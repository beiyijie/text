package com.apitestforge.modules.endpoint;

import jakarta.validation.constraints.NotBlank;

public record ApiModuleRequest(@NotBlank String name, String description, Integer sortOrder) {
}
