package ru.diplom.client.model.board;

import ru.diplom.client.model.BoardRole;
import ru.diplom.client.model.auth.UserResponse;

import java.time.Instant;
import java.util.UUID;

public record BoardMemberResponse(
        UUID id,
        UserResponse user,
        BoardRole role,
        Instant joinedAt
) {}
