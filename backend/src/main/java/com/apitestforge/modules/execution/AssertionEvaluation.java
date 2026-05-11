package com.apitestforge.modules.execution;

public record AssertionEvaluation(boolean passed, String failReason) {
    public static AssertionEvaluation success() {
        return new AssertionEvaluation(true, null);
    }

    public static AssertionEvaluation failed(String reason) {
        return new AssertionEvaluation(false, reason);
    }
}
