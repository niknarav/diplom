package ru.diplom.client.model.sprint;

import java.util.UUID;

public record SprintStatisticsResponse(
        UUID sprintId,
        int totalCards,
        int completedCards,
        int totalPoints,
        int completedPoints,
        int remainingPoints
) {}
