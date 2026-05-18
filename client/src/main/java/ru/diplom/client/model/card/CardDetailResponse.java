package ru.diplom.client.model.card;

import ru.diplom.client.model.Priority;
import ru.diplom.client.model.auth.UserResponse;
import ru.diplom.client.model.comment.CommentResponse;
import ru.diplom.client.model.label.LabelResponse;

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
        UserResponse tester,
        UserResponse createdBy,
        Instant createdAt,
        Instant updatedAt,
        Long version,
        List<LabelResponse> labels,
        int commentCount,
        List<CommentResponse> comments,
        Integer storyPoints,
        UUID sprintId,
        String sprintName,
        UUID columnId,
        String columnName
) {}
