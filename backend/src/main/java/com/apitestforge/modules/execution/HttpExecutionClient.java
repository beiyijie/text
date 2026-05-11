package com.apitestforge.modules.execution;

import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

@Component
public class HttpExecutionClient {
    private final RestClient restClient = RestClient.builder().build();

    public HttpExecutionResult execute(String method, String url, Map<String, Object> headers, String body) {
        Instant start = Instant.now();
        String responseBody = restClient.method(HttpMethod.valueOf(method.toUpperCase()))
                .uri(url)
                .headers(httpHeaders -> headers.forEach((key, value) -> httpHeaders.set(key, String.valueOf(value))))
                .body(body == null || body.isBlank() ? null : body)
                .exchange((request, response) -> {
                    String text = new String(response.getBody().readAllBytes());
                    return response.getStatusCode().value() + "\n" + text;
                });
        long elapsed = Duration.between(start, Instant.now()).toMillis();
        String[] parts = responseBody.split("\n", 2);
        return new HttpExecutionResult(Integer.parseInt(parts[0]), parts.length > 1 ? parts[1] : "", elapsed);
    }
}
