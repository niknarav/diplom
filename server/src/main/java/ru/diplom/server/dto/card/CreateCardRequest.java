package ru.diplom.server.dto.card;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import ru.diplom.server.models.enums.Priority;

import java.time.LocalDate;
import java.util.UUID;

public record CreateCardRequest(
        @NotBlank @Size(min = 1, max = 200) String title,
        @Size(max = 5000) String description,
        Priority priority,
        LocalDate dueDate,
        UUID assigneeId,
        Boolean keepInBacklog
) {}
