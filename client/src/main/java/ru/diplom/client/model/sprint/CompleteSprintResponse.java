package ru.diplom.client.model.sprint;

public record CompleteSprintResponse(
        SprintResponse completedSprint,
        SprintResponse nextSprint
) {}
