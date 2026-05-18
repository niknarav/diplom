package ru.diplom.client.model.card;

import ru.diplom.client.model.Priority;

import java.time.LocalDate;
import java.util.UUID;

public record UpdateCardRequest(
        String title,
        String description,
        Priority priority,
        LocalDate dueDate,
        UUID assigneeId,
        UUID testerId,
        Long version,
        Integer storyPoints,
        UUID sprintId
) {}
