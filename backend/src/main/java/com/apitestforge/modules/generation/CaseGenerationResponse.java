package com.apitestforge.modules.generation;

import java.util.List;

public record CaseGenerationResponse(String source, List<CaseDraft> drafts) {
}
