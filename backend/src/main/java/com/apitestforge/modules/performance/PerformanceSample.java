package com.apitestforge.modules.performance;

record PerformanceSample(boolean success, long responseTimeMs, String errorMessage) {
}
