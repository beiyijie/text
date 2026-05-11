package com.apitestforge.modules.execution;

import jakarta.validation.constraints.NotNull;

public record ExecutionRequest(@NotNull Long envId) {
}
