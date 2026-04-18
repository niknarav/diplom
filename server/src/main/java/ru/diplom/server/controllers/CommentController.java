package ru.diplom.server.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.diplom.server.dto.comment.*;
import ru.diplom.server.security.CurrentUser;
import ru.diplom.server.security.UserPrincipal;
import ru.diplom.server.services.CommentService;

import java.util.UUID;

@RestController
@RequestMapping("/api/cards/{cardId}/comments")
@RequiredArgsConstructor
@Tag(name = "Comments", description = "Card comment endpoints")
public class CommentController {

    private final CommentService commentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a comment to a card")
    public CommentResponse addComment(@PathVariable UUID cardId,
                                      @Valid @RequestBody CreateCommentRequest request,
                                      @CurrentUser UserPrincipal principal) {
        return commentService.addComment(cardId, request, principal.id());
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Update a comment")
    public CommentResponse updateComment(@PathVariable UUID cardId,
                                         @PathVariable UUID id,
                                         @Valid @RequestBody UpdateCommentRequest request,
                                         @CurrentUser UserPrincipal principal) {
        return commentService.updateComment(id, request, principal.id());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a comment")
    public void deleteComment(@PathVariable UUID cardId,
                              @PathVariable UUID id,
                              @CurrentUser UserPrincipal principal) {
        commentService.deleteComment(id, principal.id());
    }
}
