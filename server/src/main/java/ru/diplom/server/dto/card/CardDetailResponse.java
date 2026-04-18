package ru.diplom.server.dto.card;

import ru.diplom.server.dto.auth.UserResponse;
import ru.diplom.server.dto.comment.CommentResponse;
import ru.diplom.server.dto.label.LabelResponse;
import ru.diplom.server.models.enums.Priority;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CardDetailResponse(
        UUID id,
        String title,
        String description,
        double position,
        Priority priority,
        LocalDate dueDate,
        UserResponse assignee,
        UserResponse createdBy,
        Instant createdAt,
        Instant updatedAt,
        Long version,
        List<LabelResponse> labels,
        int commentCount,
        List<CommentResponse> comments
) {}
