package com.apitestforge.modules.auth;

public record LoginResponse(String token, UserProfile user) {
}
