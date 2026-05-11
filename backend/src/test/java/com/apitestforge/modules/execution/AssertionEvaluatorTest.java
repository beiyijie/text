package com.apitestforge.modules.execution;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AssertionEvaluatorTest {
    private final AssertionEvaluator evaluator = new AssertionEvaluator();

    @Test
    void statusEqualsPassesWhenStatusMatches() {
        AssertionEvaluation result = evaluator.evaluate("""
                [{"type":"STATUS_EQUALS","expected":200}]
                """, 200, "{}", 50);

        assertThat(result.passed()).isTrue();
    }

    @Test
    void jsonPathExistsPassesWhenResponseContainsPath() {
        AssertionEvaluation result = evaluator.evaluate("""
                [{"type":"JSON_PATH_EXISTS","path":"$.data.id"}]
                """, 200, "{\"data\":{\"id\":42}}", 50);

        assertThat(result.passed()).isTrue();
    }

    @Test
    void jsonPathEqualsPassesWhenValueMatches() {
        AssertionEvaluation result = evaluator.evaluate("""
                [{"type":"JSON_PATH_EQUALS","path":"$.code","expected":0}]
                """, 200, "{\"code\":0}", 50);

        assertThat(result.passed()).isTrue();
    }

    @Test
    void responseTimeLtFailsWhenActualTimeIsTooHigh() {
        AssertionEvaluation result = evaluator.evaluate("""
                [{"type":"RESPONSE_TIME_LT","expected":100}]
                """, 200, "{}", 150);

        assertThat(result.passed()).isFalse();
        assertThat(result.failReason()).contains("Response time");
    }
}
