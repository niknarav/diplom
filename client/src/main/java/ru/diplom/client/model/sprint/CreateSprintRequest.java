package ru.diplom.client.model.sprint;

import java.time.LocalDate;

public record CreateSprintRequest(
        String name,
        String goal,
        LocalDate startDate,
        LocalDate endDate
) {}
