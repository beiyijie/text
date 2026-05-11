package com.apitestforge.modules.environment;

import com.apitestforge.common.JsonUtils;
import com.apitestforge.modules.project.ProjectService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EnvironmentService {
    private final EnvironmentMapper environmentMapper;
    private final ProjectService projectService;

    public EnvironmentService(EnvironmentMapper environmentMapper, ProjectService projectService) {
        this.environmentMapper = environmentMapper;
        this.projectService = projectService;
    }

    public List<EnvironmentResponse> listByProject(Long projectId) {
        projectService.requireOwnedProject(projectId);
        return environmentMapper.selectList(new LambdaQueryWrapper<Environment>()
                        .eq(Environment::getProjectId, projectId)
                        .orderByDesc(Environment::getCreatedAt))
                .stream()
                .map(EnvironmentResponse::from)
                .toList();
    }

    public EnvironmentResponse create(Long projectId, EnvironmentRequest request) {
        projectService.requireOwnedProject(projectId);
        validateJson(request);
        Environment environment = new Environment();
        environment.setProjectId(projectId);
        environment.setName(request.name());
        environment.setBaseUrl(request.baseUrl());
        environment.setHeadersJson(defaultJson(request.headersJson()));
        environment.setVariablesJson(defaultJson(request.variablesJson()));
        environment.setTimeoutMs(request.timeoutMs() == null ? 5000 : request.timeoutMs());
        environment.setEnvType(request.envType() == null || request.envType().isBlank() ? "TEST" : request.envType());
        environmentMapper.insert(environment);
        return EnvironmentResponse.from(environment);
    }

    public EnvironmentResponse update(Long envId, EnvironmentRequest request) {
        Environment environment = environmentMapper.selectById(envId);
        if (environment == null) {
            throw new com.apitestforge.common.BusinessException(404, "Environment not found");
        }
        projectService.requireOwnedProject(environment.getProjectId());
        validateJson(request);
        environment.setName(request.name());
        environment.setBaseUrl(request.baseUrl());
        environment.setHeadersJson(defaultJson(request.headersJson()));
        environment.setVariablesJson(defaultJson(request.variablesJson()));
        environment.setTimeoutMs(request.timeoutMs() == null ? 5000 : request.timeoutMs());
        environment.setEnvType(request.envType() == null || request.envType().isBlank() ? "TEST" : request.envType());
        environmentMapper.updateById(environment);
        return EnvironmentResponse.from(environment);
    }

    public void delete(Long envId) {
        Environment environment = environmentMapper.selectById(envId);
        if (environment == null) {
            throw new com.apitestforge.common.BusinessException(404, "Environment not found");
        }
        projectService.requireOwnedProject(environment.getProjectId());
        environmentMapper.deleteById(envId);
    }

    private void validateJson(EnvironmentRequest request) {
        JsonUtils.parseObjectOrEmpty(request.headersJson());
        JsonUtils.parseObjectOrEmpty(request.variablesJson());
    }

    private String defaultJson(String value) {
        return value == null || value.isBlank() ? "{}" : value;
    }
}
