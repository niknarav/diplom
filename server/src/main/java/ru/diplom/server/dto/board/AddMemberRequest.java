package ru.diplom.server.dto.board;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import ru.diplom.server.models.enums.BoardRole;

public record AddMemberRequest(
        @NotBlank @Email String email,
        @NotNull BoardRole role
) {}
