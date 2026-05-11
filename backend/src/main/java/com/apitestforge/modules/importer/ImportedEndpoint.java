package com.apitestforge.modules.importer;

public record ImportedEndpoint(
        String moduleName,
        String name,
        String method,
        String path,
        String description,
        String requestSchemaJson,
        String responseSchemaJson) {
}
