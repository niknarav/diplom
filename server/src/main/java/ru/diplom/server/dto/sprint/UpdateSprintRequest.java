package ru.diplom.server.dto.sprint;

import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record UpdateSprintRequest(
        @Size(min = 1, max = 100) String name,
        @Size(max = 1000) String goal,
        LocalDate startDate,
        LocalDate endDate
) {}
