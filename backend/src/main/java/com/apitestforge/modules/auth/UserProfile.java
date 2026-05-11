package com.apitestforge.modules.auth;

public record UserProfile(Long id, String username, String nickname, String email) {
    public static UserProfile from(User user) {
        return new UserProfile(user.getId(), user.getUsername(), user.getNickname(), user.getEmail());
    }
}
