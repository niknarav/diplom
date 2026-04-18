package ru.diplom.server.dto.column;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateColumnRequest(
        @NotBlank @Size(min = 1, max = 50) String name,
        Integer wipLimit
) {}
