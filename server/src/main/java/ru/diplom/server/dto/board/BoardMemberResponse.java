package ru.diplom.server.dto.board;

import ru.diplom.server.dto.auth.UserResponse;
import ru.diplom.server.models.enums.BoardRole;

import java.time.Instant;
import java.util.UUID;

public record BoardMemberResponse(
        UUID id,
        UserResponse user,
        BoardRole role,
        Instant joinedAt
) {}
