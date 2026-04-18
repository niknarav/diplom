package ru.diplom.server.dto.websocket;

import java.time.Instant;
import java.util.UUID;

public record BoardEvent(
        String type,
        UUID boardId,
        UUID userId,
        Object payload,
        Instant timestamp
) {
    public static BoardEvent of(String type, UUID boardId, UUID userId, Object payload) {
        return new BoardEvent(type, boardId, userId, payload, Instant.now());
    }
}
