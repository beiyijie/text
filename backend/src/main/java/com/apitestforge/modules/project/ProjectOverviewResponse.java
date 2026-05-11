package com.apitestforge.modules.project;

public record ProjectOverviewResponse(Long projectId, long interfaceCount, long caseCount, String recentPassRate) {
}
