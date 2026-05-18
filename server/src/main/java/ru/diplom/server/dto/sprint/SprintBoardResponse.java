package ru.diplom.server.dto.sprint;

import ru.diplom.server.dto.column.ColumnResponse;
import ru.diplom.server.models.enums.SprintStatus;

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
