package com.apitestforge.modules.importer;

import java.util.List;

public record OpenApiImportPlan(List<ImportedModule> modules, List<ImportedEndpoint> endpoints) {
}
