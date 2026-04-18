package ru.diplom.server.dto.board;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateBoardRequest(
        @NotBlank @Size(min = 1, max = 100) String name,
        @Size(max = 500) String description
) {}
