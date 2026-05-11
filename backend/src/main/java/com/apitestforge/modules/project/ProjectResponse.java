package com.apitestforge.modules.project;

public record ProjectResponse(Long id, String name, String description, Long ownerId, String status) {
    public static ProjectResponse from(Project project) {
        return new ProjectResponse(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getOwnerId(),
                project.getStatus());
    }
}
