package ru.diplom.client.model.card;

import java.util.UUID;

public record AssignedCardResponse(
        CardResponse card,
        UUID boardId,
        String boardName,
        UUID columnId,
        String columnName,
        double columnPosition
) {}
