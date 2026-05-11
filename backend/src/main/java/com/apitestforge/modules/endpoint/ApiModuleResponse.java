package com.apitestforge.modules.endpoint;

public record ApiModuleResponse(Long id, Long projectId, String name, String description, Integer sortOrder) {
    public static ApiModuleResponse from(ApiModule module) {
        return new ApiModuleResponse(
                module.getId(),
                module.getProjectId(),
                module.getName(),
                module.getDescription(),
                module.getSortOrder());
    }
}
