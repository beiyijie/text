package com.apitestforge.modules.project;

import com.apitestforge.common.BusinessException;
import com.apitestforge.modules.auth.SecurityUtils;
import com.apitestforge.modules.endpoint.ApiEndpoint;
import com.apitestforge.modules.endpoint.ApiEndpointMapper;
import com.apitestforge.modules.execution.TestRun;
import com.apitestforge.modules.execution.TestRunMapper;
import com.apitestforge.modules.testcase.TestCase;
import com.apitestforge.modules.testcase.TestCaseMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class ProjectService {
    private final ProjectMapper projectMapper;
    private final ApiEndpointMapper endpointMapper;
    private final TestCaseMapper testCaseMapper;
    private final TestRunMapper testRunMapper;

    public ProjectService(ProjectMapper projectMapper, ApiEndpointMapper endpointMapper, TestCaseMapper testCaseMapper, TestRunMapper testRunMapper) {
        this.projectMapper = projectMapper;
        this.endpointMapper = endpointMapper;
        this.testCaseMapper = testCaseMapper;
        this.testRunMapper = testRunMapper;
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
        Long interfaceCount = endpointMapper.selectCount(new LambdaQueryWrapper<ApiEndpoint>()
                .eq(ApiEndpoint::getProjectId, projectId));
        List<Long> endpointIds = endpointMapper.selectList(new LambdaQueryWrapper<ApiEndpoint>()
                        .eq(ApiEndpoint::getProjectId, projectId))
                .stream()
                .map(ApiEndpoint::getId)
                .toList();
        Long caseCount = endpointIds.isEmpty() ? 0L : testCaseMapper.selectCount(new LambdaQueryWrapper<TestCase>()
                .in(TestCase::getApiId, endpointIds));
        List<TestRun> runs = testRunMapper.selectList(new LambdaQueryWrapper<TestRun>()
                .eq(TestRun::getProjectId, projectId)
                .orderByDesc(TestRun::getId)
                .last("LIMIT 20"));
        int total = runs.stream().mapToInt(run -> run.getTotal() == null ? 0 : run.getTotal()).sum();
        int passed = runs.stream().mapToInt(run -> run.getPassed() == null ? 0 : run.getPassed()).sum();
        String passRate = total == 0
                ? "0%"
                : BigDecimal.valueOf(passed * 100.0 / total).setScale(2, RoundingMode.HALF_UP) + "%";
        return new ProjectOverviewResponse(projectId, interfaceCount.intValue(), caseCount.intValue(), passRate);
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
