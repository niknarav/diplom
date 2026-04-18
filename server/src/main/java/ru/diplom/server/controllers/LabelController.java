package ru.diplom.server.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.diplom.server.dto.label.*;
import ru.diplom.server.security.CurrentUser;
import ru.diplom.server.security.UserPrincipal;
import ru.diplom.server.services.LabelService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/boards/{boardId}/labels")
@RequiredArgsConstructor
@Tag(name = "Labels", description = "Board label management endpoints")
public class LabelController {

    private final LabelService labelService;

    @GetMapping
    @Operation(summary = "Get all labels for a board")
    public List<LabelResponse> getLabels(@PathVariable UUID boardId,
                                         @CurrentUser UserPrincipal principal) {
        return labelService.getBoardLabels(boardId, principal.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new label")
    public LabelResponse createLabel(@PathVariable UUID boardId,
                                     @Valid @RequestBody CreateLabelRequest request,
                                     @CurrentUser UserPrincipal principal) {
        return labelService.createLabel(boardId, request, principal.id());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a label")
    public void deleteLabel(@PathVariable UUID boardId,
                            @PathVariable UUID id,
                            @CurrentUser UserPrincipal principal) {
        labelService.deleteLabel(id, principal.id());
    }
}
