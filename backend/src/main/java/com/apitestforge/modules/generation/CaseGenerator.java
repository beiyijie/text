package com.apitestforge.modules.generation;

import com.apitestforge.modules.endpoint.ApiEndpoint;

import java.util.List;

public interface CaseGenerator {
    List<CaseDraft> generate(ApiEndpoint endpoint);
}
