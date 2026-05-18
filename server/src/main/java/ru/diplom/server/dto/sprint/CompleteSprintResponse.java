package ru.diplom.server.dto.sprint;

public record CompleteSprintResponse(
        SprintResponse completedSprint,
        SprintResponse nextSprint
) {}
