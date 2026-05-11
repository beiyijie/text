package com.apitestforge.modules.generation;

import com.apitestforge.modules.endpoint.ApiEndpoint;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RuleCaseGeneratorTest {
    @Test
    void generatesPositiveMissingRequiredTypeMismatchAndAuthCases() {
        ApiEndpoint endpoint = new ApiEndpoint();
        endpoint.setName("Login");
        endpoint.setMethod("POST");
        endpoint.setPath("/api/login");
        endpoint.setRequestSchemaJson("""
                {"required":["username","password"],"properties":{"username":{"type":"string"},"password":{"type":"string"},"age":{"type":"integer"}}}
                """);

        RuleBasedCaseGenerator generator = new RuleBasedCaseGenerator();
        List<CaseDraft> drafts = generator.generate(endpoint);

        assertThat(drafts).extracting(CaseDraft::caseType)
                .contains("POSITIVE", "NEGATIVE", "BOUNDARY", "AUTH");
        assertThat(drafts).anyMatch(draft -> draft.name().contains("正常"));
        assertThat(drafts).anyMatch(draft -> draft.name().contains("缺少必填"));
        assertThat(drafts).anyMatch(draft -> draft.name().contains("类型错误"));
        assertThat(drafts).anyMatch(draft -> draft.name().contains("缺少认证"));
    }
}
