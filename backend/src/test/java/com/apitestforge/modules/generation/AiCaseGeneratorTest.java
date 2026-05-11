package com.apitestforge.modules.generation;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AiCaseGeneratorTest {
    @Test
    void parsesDraftsFromProviderResponse() {
        AiCaseGenerator generator = new AiCaseGenerator(null);

        List<CaseDraft> drafts = generator.parseDrafts("""
                {"drafts":[{"name":"AI 正常请求","caseType":"POSITIVE","priority":"P0","requestHeadersJson":"{}","requestParamsJson":"{}","requestBodyJson":"{}","expectedStatus":200,"assertRulesJson":"[]","description":"AI generated"}]}
                """);

        assertThat(drafts).hasSize(1);
        assertThat(drafts.get(0).name()).isEqualTo("AI 正常请求");
        assertThat(drafts.get(0).caseType()).isEqualTo("POSITIVE");
        assertThat(drafts.get(0).expectedStatus()).isEqualTo(200);
    }

    @Test
    void parsesDraftsFromOpenAiCompatibleChoices() {
        AiCaseGenerator generator = new AiCaseGenerator(null);

        List<CaseDraft> drafts = generator.parseDrafts("""
                {"choices":[{"message":{"content":"```json\\n{\\"drafts\\":[{\\"name\\":\\"AI 缺少认证\\",\\"caseType\\":\\"AUTH\\",\\"priority\\":\\"P1\\",\\"requestHeadersJson\\":\\"{}\\",\\"requestParamsJson\\":\\"{}\\",\\"requestBodyJson\\":\\"{}\\",\\"expectedStatus\\":401,\\"assertRulesJson\\":\\"[]\\",\\"description\\":\\"AI generated\\"}]}\\n```"}}]}
                """);

        assertThat(drafts).hasSize(1);
        assertThat(drafts.get(0).name()).isEqualTo("AI 缺少认证");
        assertThat(drafts.get(0).caseType()).isEqualTo("AUTH");
    }
}
