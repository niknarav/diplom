package ru.diplom.server.dto.board;

import ru.diplom.server.dto.auth.UserResponse;
import ru.diplom.server.dto.column.ColumnResponse;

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
