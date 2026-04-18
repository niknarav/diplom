package ru.diplom.server.dto.board;

import jakarta.validation.constraints.Size;

public record UpdateBoardRequest(
        @Size(min = 1, max = 100) String name,
        @Size(max = 500) String description
) {}
