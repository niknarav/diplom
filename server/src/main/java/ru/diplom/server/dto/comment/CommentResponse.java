package ru.diplom.server.dto.comment;

import ru.diplom.server.dto.auth.UserResponse;

import java.time.Instant;
import java.util.UUID;

public record CommentResponse(
        UUID id,
        UserResponse author,
        String text,
        Instant createdAt,
        Instant editedAt
) {}
