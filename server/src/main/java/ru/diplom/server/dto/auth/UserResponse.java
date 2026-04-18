package ru.diplom.server.dto.auth;

import ru.diplom.server.models.enums.UserRole;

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
