package com.apitestforge.modules.project;

import com.apitestforge.common.BusinessException;
import com.apitestforge.modules.auth.SecurityUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProjectService {
    private final ProjectMapper projectMapper;

    public ProjectService(ProjectMapper projectMapper) {
        this.projectMapper = projectMapper;
    }

    public List<ProjectResponse> listMine() {
        Long userId = SecurityUtils.currentUserId();
        return projectMapper.selectList(new LambdaQueryWrapper<Project>()
                        .eq(Project::getOwnerId, userId)
                        .orderByDesc(Project::getCreatedAt))
                .stream()
                .map(ProjectResponse::from)
                .toList();
    }

    public ProjectResponse create(ProjectCreateRequest request) {
        Project project = new Project();
        project.setName(request.name());
        project.setDescription(request.description());
        project.setOwnerId(SecurityUtils.currentUserId());
        project.setStatus("ACTIVE");
        projectMapper.insert(project);
        return ProjectResponse.from(project);
    }

    public ProjectResponse get(Long projectId) {
        return ProjectResponse.from(requireOwnedProject(projectId));
    }

    public ProjectResponse update(Long projectId, ProjectUpdateRequest request) {
        Project project = requireOwnedProject(projectId);
        project.setName(request.name());
        project.setDescription(request.description());
        project.setStatus(request.status() == null || request.status().isBlank() ? project.getStatus() : request.status());
        projectMapper.updateById(project);
        return ProjectResponse.from(project);
    }

    public void delete(Long projectId) {
        requireOwnedProject(projectId);
        projectMapper.deleteById(projectId);
    }

    public ProjectOverviewResponse overview(Long projectId) {
        requireOwnedProject(projectId);
        return new ProjectOverviewResponse(projectId, 0, 0, "0%");
    }

    public Project requireOwnedProject(Long projectId) {
        Long userId = SecurityUtils.currentUserId();
        Project project = projectMapper.selectById(projectId);
        if (project == null || !userId.equals(project.getOwnerId())) {
            throw new BusinessException(404, "Project not found");
        }
        return project;
    }
}
