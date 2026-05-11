package com.apitestforge.modules.endpoint;

import com.apitestforge.common.BusinessException;
import com.apitestforge.modules.project.ProjectService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EndpointService {
    private final ApiModuleMapper moduleMapper;
    private final ApiEndpointMapper endpointMapper;
    private final ProjectService projectService;

    public EndpointService(ApiModuleMapper moduleMapper, ApiEndpointMapper endpointMapper, ProjectService projectService) {
        this.moduleMapper = moduleMapper;
        this.endpointMapper = endpointMapper;
        this.projectService = projectService;
    }

    public List<ApiModuleResponse> listModules(Long projectId) {
        projectService.requireOwnedProject(projectId);
        return moduleMapper.selectList(new LambdaQueryWrapper<ApiModule>()
                        .eq(ApiModule::getProjectId, projectId)
                        .orderByAsc(ApiModule::getSortOrder)
                        .orderByAsc(ApiModule::getId))
                .stream()
                .map(ApiModuleResponse::from)
                .toList();
    }

    public ApiModuleResponse createModule(Long projectId, ApiModuleRequest request) {
        projectService.requireOwnedProject(projectId);
        ApiModule module = new ApiModule();
        module.setProjectId(projectId);
        module.setName(request.name());
        module.setDescription(request.description());
        module.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        moduleMapper.insert(module);
        return ApiModuleResponse.from(module);
    }

    public ApiModuleResponse updateModule(Long moduleId, ApiModuleRequest request) {
        ApiModule module = requireModule(moduleId);
        projectService.requireOwnedProject(module.getProjectId());
        module.setName(request.name());
        module.setDescription(request.description());
        module.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        moduleMapper.updateById(module);
        return ApiModuleResponse.from(module);
    }

    public void deleteModule(Long moduleId) {
        ApiModule module = requireModule(moduleId);
        projectService.requireOwnedProject(module.getProjectId());
        moduleMapper.deleteById(moduleId);
    }

    public List<ApiEndpointResponse> listEndpoints(Long projectId, Long moduleId, String method, String keyword) {
        projectService.requireOwnedProject(projectId);
        LambdaQueryWrapper<ApiEndpoint> query = new LambdaQueryWrapper<ApiEndpoint>()
                .eq(ApiEndpoint::getProjectId, projectId)
                .eq(moduleId != null, ApiEndpoint::getModuleId, moduleId)
                .eq(method != null && !method.isBlank(), ApiEndpoint::getMethod, method)
                .and(keyword != null && !keyword.isBlank(), wrapper -> wrapper
                        .like(ApiEndpoint::getName, keyword)
                        .or()
                        .like(ApiEndpoint::getPath, keyword))
                .orderByAsc(ApiEndpoint::getPath);
        return endpointMapper.selectList(query).stream().map(ApiEndpointResponse::from).toList();
    }

    public ApiEndpointResponse getEndpoint(Long apiId) {
        ApiEndpoint endpoint = requireEndpoint(apiId);
        projectService.requireOwnedProject(endpoint.getProjectId());
        return ApiEndpointResponse.from(endpoint);
    }

    public ApiEndpointResponse updateEndpoint(Long apiId, ApiEndpointResponse request) {
        ApiEndpoint endpoint = requireEndpoint(apiId);
        projectService.requireOwnedProject(endpoint.getProjectId());
        endpoint.setName(request.name());
        endpoint.setDescription(request.description());
        endpoint.setModuleId(request.moduleId());
        endpointMapper.updateById(endpoint);
        return ApiEndpointResponse.from(endpoint);
    }

    public ApiModule requireModule(Long moduleId) {
        ApiModule module = moduleMapper.selectById(moduleId);
        if (module == null) {
            throw new BusinessException(404, "Module not found");
        }
        return module;
    }

    public ApiEndpoint requireEndpoint(Long apiId) {
        ApiEndpoint endpoint = endpointMapper.selectById(apiId);
        if (endpoint == null) {
            throw new BusinessException(404, "Endpoint not found");
        }
        return endpoint;
    }
}
