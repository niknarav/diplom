package ru.diplom.client.model.auth;

import ru.diplom.client.model.UserRole;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String username,
        String email,
        String displayName,
        String avatarUrl,
        UserRole role,
        Instant createdAt
) {}
