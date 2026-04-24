package ru.diplom.server.dto.card;

import java.util.UUID;

/**
 * Карточка с контекстом доски и колонки. Используется для агрегированного
 * вывода «мои карточки» на стороне клиента (личный канбан).
 */
public record AssignedCardResponse(
        CardResponse card,
        UUID boardId,
        String boardName,
        UUID columnId,
        String columnName,
        double columnPosition
) {}
