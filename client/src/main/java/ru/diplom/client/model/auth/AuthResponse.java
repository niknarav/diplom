package ru.diplom.client.model.auth;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        UserResponse user
) {}
