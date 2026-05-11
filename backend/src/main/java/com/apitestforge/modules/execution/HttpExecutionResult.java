package com.apitestforge.modules.execution;

public record HttpExecutionResult(int status, String body, long responseTimeMs) {
}
