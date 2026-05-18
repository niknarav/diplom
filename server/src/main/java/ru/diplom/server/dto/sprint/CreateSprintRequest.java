package ru.diplom.server.dto.sprint;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateSprintRequest(
        @NotBlank @Size(max = 100) String name,
        @Size(max = 1000) String goal,
        LocalDate startDate,
        LocalDate endDate
) {}
