package com.apitestforge.modules.project;

import jakarta.validation.constraints.NotBlank;

public record ProjectUpdateRequest(@NotBlank String name, String description, String status) {
}
