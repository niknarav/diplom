package ru.diplom.server.dto.board;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import ru.diplom.server.models.enums.BoardRole;

public record AddMemberRequest(
        @NotBlank String email,
        @NotNull BoardRole role
) {}
