package ru.diplom.client.model.board;

import ru.diplom.client.model.auth.UserResponse;
import ru.diplom.client.model.column.ColumnResponse;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record BoardDetailResponse(
        UUID id,
        String name,
        String description,
        UserResponse owner,
        Instant createdAt,
        Instant updatedAt,
        List<BoardMemberResponse> members,
        List<ColumnResponse> columns
) {}
