package com.apitestforge.modules.execution;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class VariableResolverTest {
    private final VariableResolver resolver = new VariableResolver();

    @Test
    void replacesPathVariablesFromEnvironment() {
        String result = resolver.resolve("/users/{{userId}}", Map.of("userId", "42"));

        assertThat(result).isEqualTo("/users/42");
    }

    @Test
    void replacesHeaderVariablesFromEnvironment() {
        String result = resolver.resolve("Bearer {{token}}", Map.of("token", "abc"));

        assertThat(result).isEqualTo("Bearer abc");
    }
}
