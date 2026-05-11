package com.apitestforge.modules.importer;

import com.apitestforge.common.BusinessException;
import com.apitestforge.common.JsonUtils;
import com.apitestforge.modules.endpoint.ApiEndpoint;
import com.apitestforge.modules.endpoint.ApiEndpointMapper;
import com.apitestforge.modules.endpoint.ApiModule;
import com.apitestforge.modules.endpoint.ApiModuleMapper;
import com.apitestforge.modules.project.ProjectService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.parser.OpenAPIV3Parser;
import io.swagger.v3.parser.core.models.ParseOptions;
import io.swagger.v3.parser.core.models.SwaggerParseResult;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class OpenApiImportService {
    private final ApiDocMapper apiDocMapper;
    private final ApiModuleMapper moduleMapper;
    private final ApiEndpointMapper endpointMapper;
    private final ProjectService projectService;
    private final RestClient restClient = RestClient.create();

    public OpenApiImportService(ApiDocMapper apiDocMapper, ApiModuleMapper moduleMapper,
                                ApiEndpointMapper endpointMapper, ProjectService projectService) {
        this.apiDocMapper = apiDocMapper;
        this.moduleMapper = moduleMapper;
        this.endpointMapper = endpointMapper;
        this.projectService = projectService;
    }

    public ImportResultResponse importContent(Long projectId, String name, String sourceType, String sourceUrl, String content) {
        projectService.requireOwnedProject(projectId);
        OpenApiImportPlan plan = normalize(content);
        ApiDoc doc = new ApiDoc();
        doc.setProjectId(projectId);
        doc.setName(name);
        doc.setSourceType(sourceType);
        doc.setSourceUrl(sourceUrl);
        doc.setContentJson(content);
        apiDocMapper.insert(doc);

        Map<String, Long> moduleIds = new LinkedHashMap<>();
        for (ImportedModule importedModule : plan.modules()) {
            ApiModule module = findOrCreateModule(projectId, importedModule.name());
            moduleIds.put(importedModule.name(), module.getId());
        }
        for (ImportedEndpoint importedEndpoint : plan.endpoints()) {
            ApiEndpoint endpoint = new ApiEndpoint();
            endpoint.setProjectId(projectId);
            endpoint.setModuleId(moduleIds.get(importedEndpoint.moduleName()));
            endpoint.setName(importedEndpoint.name());
            endpoint.setMethod(importedEndpoint.method());
            endpoint.setPath(importedEndpoint.path());
            endpoint.setDescription(importedEndpoint.description());
            endpoint.setRequestSchemaJson(importedEndpoint.requestSchemaJson());
            endpoint.setResponseSchemaJson(importedEndpoint.responseSchemaJson());
            endpointMapper.insert(endpoint);
        }
        return new ImportResultResponse(plan.modules().size(), plan.endpoints().size());
    }

    public ImportResultResponse importUrl(Long projectId, ImportUrlRequest request) {
        JsonUtils.parseObjectOrEmpty(request.headersJson());
        String content = restClient.get().uri(request.url()).retrieve().body(String.class);
        if (content == null || content.isBlank()) {
            throw new BusinessException(400, "Remote OpenAPI document is empty");
        }
        return importContent(projectId, request.name(), "URL", request.url(), content);
    }

    public OpenApiImportPlan normalize(String content) {
        ParseOptions options = new ParseOptions();
        options.setResolve(false);
        SwaggerParseResult result = new OpenAPIV3Parser().readContents(content, null, options);
        OpenAPI openAPI = result.getOpenAPI();
        if (openAPI == null || openAPI.getPaths() == null) {
            throw new BusinessException(400, "Invalid OpenAPI document");
        }
        Map<String, ImportedModule> modules = new LinkedHashMap<>();
        List<ImportedEndpoint> endpoints = new ArrayList<>();
        openAPI.getPaths().forEach((path, pathItem) -> collectOperations(path, pathItem, modules, endpoints));
        return new OpenApiImportPlan(new ArrayList<>(modules.values()), endpoints);
    }

    private void collectOperations(String path, PathItem pathItem,
                                   Map<String, ImportedModule> modules,
                                   List<ImportedEndpoint> endpoints) {
        pathItem.readOperationsMap().forEach((method, operation) -> {
            String moduleName = moduleName(operation);
            modules.putIfAbsent(moduleName, new ImportedModule(moduleName));
            endpoints.add(new ImportedEndpoint(
                    moduleName,
                    endpointName(operation, method.name(), path),
                    method.name(),
                    path,
                    operation.getDescription(),
                    schemaJson(operation.getRequestBody()),
                    schemaJson(operation.getResponses())));
        });
    }

    private String moduleName(Operation operation) {
        if (operation.getTags() == null || operation.getTags().isEmpty()) {
            return "Default";
        }
        return operation.getTags().get(0);
    }

    private String endpointName(Operation operation, String method, String path) {
        if (operation.getSummary() != null && !operation.getSummary().isBlank()) {
            return operation.getSummary();
        }
        if (operation.getOperationId() != null && !operation.getOperationId().isBlank()) {
            return operation.getOperationId();
        }
        return method + " " + path;
    }

    private String schemaJson(Object value) {
        if (value == null) {
            return "{}";
        }
        if (value instanceof Schema<?> schema && schema.get$ref() != null) {
            return JsonUtils.toJson(Map.of("$ref", schema.get$ref()));
        }
        return JsonUtils.toJson(value);
    }

    private ApiModule findOrCreateModule(Long projectId, String name) {
        ApiModule existing = moduleMapper.selectOne(new LambdaQueryWrapper<ApiModule>()
                .eq(ApiModule::getProjectId, projectId)
                .eq(ApiModule::getName, name)
                .last("LIMIT 1"));
        if (existing != null) {
            return existing;
        }
        ApiModule module = new ApiModule();
        module.setProjectId(projectId);
        module.setName(name);
        module.setSortOrder(0);
        moduleMapper.insert(module);
        return module;
    }
}
