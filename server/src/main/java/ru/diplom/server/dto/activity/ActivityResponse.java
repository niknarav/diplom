package ru.diplom.server.dto.activity;

import ru.diplom.server.dto.auth.UserResponse;
import ru.diplom.server.models.enums.ActivityAction;

import java.time.Instant;
import java.util.UUID;

public record ActivityResponse(
        UUID id,
        UserResponse user,
        ActivityAction action,
        String targetType,
        UUID targetId,
        String details,
        Instant createdAt
) {}
