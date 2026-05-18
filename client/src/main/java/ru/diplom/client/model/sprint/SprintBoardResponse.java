package ru.diplom.client.model.sprint;

import ru.diplom.client.model.column.ColumnResponse;

import java.util.List;
import java.util.UUID;

public record SprintBoardResponse(
        UUID boardId,
        String boardName,
        UUID sprintId,
        String sprintName,
        SprintStatus sprintStatus,
        List<ColumnResponse> columns
) {}
