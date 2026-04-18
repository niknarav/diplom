package ru.diplom.server.dto.column;

import jakarta.validation.constraints.Size;

public record UpdateColumnRequest(
        @Size(min = 1, max = 50) String name,
        Integer wipLimit
) {}
