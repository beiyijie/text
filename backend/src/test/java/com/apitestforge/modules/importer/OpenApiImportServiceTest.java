package com.apitestforge.modules.importer;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OpenApiImportServiceTest {
    @Test
    void normalizeOpenApiDocumentIntoModulesAndEndpoints() {
        String json = """
                {
                  "openapi": "3.0.1",
                  "info": { "title": "Demo", "version": "1.0" },
                  "paths": {
                    "/api/users": {
                      "get": {
                        "tags": ["User"],
                        "summary": "List users",
                        "responses": { "200": { "description": "ok" } }
                      }
                    }
                  }
                }
                """;

        OpenApiImportService service = new OpenApiImportService(null, null, null, null);
        OpenApiImportPlan plan = service.normalize(json);

        assertThat(plan.modules()).extracting(ImportedModule::name).containsExactly("User");
        assertThat(plan.endpoints()).hasSize(1);
        ImportedEndpoint endpoint = plan.endpoints().get(0);
        assertThat(endpoint.method()).isEqualTo("GET");
        assertThat(endpoint.path()).isEqualTo("/api/users");
        assertThat(endpoint.name()).isEqualTo("List users");
    }
}
