package ru.diplom.server.dto.column;

import ru.diplom.server.dto.card.CardResponse;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ColumnResponse(
        UUID id,
        String name,
        double position,
        Integer wipLimit,
        Instant createdAt,
        List<CardResponse> cards
) {}
