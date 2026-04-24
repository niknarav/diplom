package ru.diplom.client.model.board;

import ru.diplom.client.model.auth.UserResponse;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record BoardResponse(
        UUID id,
        String name,
        String description,
        UserResponse owner,
        Instant createdAt,
        Instant updatedAt,
        List<BoardMemberResponse> members
) {}
