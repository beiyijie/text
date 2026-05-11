package com.apitestforge.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "apitestforge.jwt")
public record JwtProperties(String secret, long ttlMinutes) {
}
