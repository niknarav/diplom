package ru.diplom.client.model.column;

import ru.diplom.client.model.card.CardResponse;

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
