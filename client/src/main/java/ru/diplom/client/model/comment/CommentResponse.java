package ru.diplom.client.model.comment;

import ru.diplom.client.model.auth.UserResponse;

import java.time.Instant;
import java.util.UUID;

public record CommentResponse(
        UUID id,
        UserResponse author,
        String text,
        Instant createdAt,
        Instant editedAt
) {}
