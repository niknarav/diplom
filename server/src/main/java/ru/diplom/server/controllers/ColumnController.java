package ru.diplom.server.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.diplom.server.dto.column.*;
import ru.diplom.server.security.CurrentUser;
import ru.diplom.server.security.UserPrincipal;
import ru.diplom.server.services.BoardColumnService;

import java.util.UUID;

@RestController
@RequestMapping("/api/boards/{boardId}/columns")
@RequiredArgsConstructor
@Tag(name = "Columns", description = "Board column management endpoints")
public class ColumnController {

    private final BoardColumnService boardColumnService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new column")
    public ColumnResponse createColumn(@PathVariable UUID boardId,
                                       @Valid @RequestBody CreateColumnRequest request,
                                       @CurrentUser UserPrincipal principal) {
        return boardColumnService.createColumn(boardId, request, principal.id());
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Update column name or WIP limit")
    public ColumnResponse updateColumn(@PathVariable UUID boardId,
                                       @PathVariable UUID id,
                                       @Valid @RequestBody UpdateColumnRequest request,
                                       @CurrentUser UserPrincipal principal) {
        return boardColumnService.updateColumn(id, request, principal.id());
    }

    @PatchMapping("/{id}/position")
    @Operation(summary = "Move column to a new position")
    public ColumnResponse moveColumn(@PathVariable UUID boardId,
                                     @PathVariable UUID id,
                                     @RequestBody MoveColumnRequest request,
                                     @CurrentUser UserPrincipal principal) {
        return boardColumnService.moveColumn(id, request, principal.id());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a column")
    public void deleteColumn(@PathVariable UUID boardId,
                             @PathVariable UUID id,
                             @CurrentUser UserPrincipal principal) {
        boardColumnService.deleteColumn(id, principal.id());
    }
}
