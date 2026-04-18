package ru.diplom.server.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.diplom.server.dto.activity.ActivityResponse;
import ru.diplom.server.dto.board.*;
import ru.diplom.server.security.CurrentUser;
import ru.diplom.server.security.UserPrincipal;
import ru.diplom.server.services.BoardService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/boards")
@RequiredArgsConstructor
@Tag(name = "Boards", description = "Board management endpoints")
public class BoardController {

    private final BoardService boardService;

    @GetMapping
    @Operation(summary = "Get all boards for current user")
    public List<BoardResponse> getBoards(@CurrentUser UserPrincipal principal) {
        return boardService.getUserBoards(principal.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new board")
    public BoardResponse createBoard(@Valid @RequestBody CreateBoardRequest request,
                                     @CurrentUser UserPrincipal principal) {
        return boardService.createBoard(request, principal.id());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get board details with columns and cards")
    public BoardDetailResponse getBoardDetail(@PathVariable UUID id,
                                              @CurrentUser UserPrincipal principal) {
        return boardService.getBoardDetail(id, principal.id());
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Update board name or description")
    public BoardResponse updateBoard(@PathVariable UUID id,
                                     @Valid @RequestBody UpdateBoardRequest request,
                                     @CurrentUser UserPrincipal principal) {
        return boardService.updateBoard(id, request, principal.id());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a board")
    public void deleteBoard(@PathVariable UUID id, @CurrentUser UserPrincipal principal) {
        boardService.deleteBoard(id, principal.id());
    }

    @PostMapping("/{id}/members")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a member to the board")
    public BoardMemberResponse addMember(@PathVariable UUID id,
                                         @Valid @RequestBody AddMemberRequest request,
                                         @CurrentUser UserPrincipal principal) {
        return boardService.addMember(id, request, principal.id());
    }

    @DeleteMapping("/{id}/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove a member from the board")
    public void removeMember(@PathVariable UUID id,
                             @PathVariable UUID userId,
                             @CurrentUser UserPrincipal principal) {
        boardService.removeMember(id, userId, principal.id());
    }

    @GetMapping("/{id}/activity")
    @Operation(summary = "Get board activity feed")
    public List<ActivityResponse> getActivity(@PathVariable UUID id,
                                              @RequestParam(defaultValue = "50") int limit,
                                              @CurrentUser UserPrincipal principal) {
        return boardService.getBoardActivity(id, principal.id(), limit);
    }
}
