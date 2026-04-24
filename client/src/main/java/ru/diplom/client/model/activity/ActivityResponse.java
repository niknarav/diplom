package ru.diplom.client.model.activity;

import ru.diplom.client.model.ActivityAction;
import ru.diplom.client.model.auth.UserResponse;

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
