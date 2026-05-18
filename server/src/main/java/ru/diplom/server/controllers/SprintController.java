package ru.diplom.server.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.diplom.server.dto.card.CardResponse;
import ru.diplom.server.dto.sprint.*;
import ru.diplom.server.security.CurrentUser;
import ru.diplom.server.security.UserPrincipal;
import ru.diplom.server.services.SprintService;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class SprintController {

    private final SprintService sprintService;

    @GetMapping("/api/sprints/active")
    public List<SprintResponse> getActiveSprints(@CurrentUser UserPrincipal principal) {
        return sprintService.getActiveSprints(principal.id());
    }

    @GetMapping("/api/boards/{boardId}/sprints")
    public List<SprintResponse> getSprints(
            @PathVariable UUID boardId,
            @CurrentUser UserPrincipal principal) {
        return sprintService.getSprints(boardId, principal.id());
    }

    @PostMapping("/api/boards/{boardId}/sprints")
    @ResponseStatus(HttpStatus.CREATED)
    public SprintResponse createSprint(
            @PathVariable UUID boardId,
            @Valid @RequestBody CreateSprintRequest request,
            @CurrentUser UserPrincipal principal) {
        return sprintService.createSprint(boardId, request, principal.id());
    }

    @PatchMapping("/api/sprints/{sprintId}")
    public SprintResponse updateSprint(
            @PathVariable UUID sprintId,
            @Valid @RequestBody UpdateSprintRequest request,
            @CurrentUser UserPrincipal principal) {
        return sprintService.updateSprint(sprintId, request, principal.id());
    }

    @PostMapping("/api/sprints/{sprintId}/start")
    public SprintResponse startSprint(
            @PathVariable UUID sprintId,
            @CurrentUser UserPrincipal principal) {
        return sprintService.startSprint(sprintId, principal.id());
    }

    @PostMapping("/api/sprints/{sprintId}/complete")
    public CompleteSprintResponse completeSprint(
            @PathVariable UUID sprintId,
            @CurrentUser UserPrincipal principal) {
        return sprintService.completeSprint(sprintId, principal.id());
    }

    @DeleteMapping("/api/sprints/{sprintId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSprint(
            @PathVariable UUID sprintId,
            @CurrentUser UserPrincipal principal) {
        sprintService.deleteSprint(sprintId, principal.id());
    }

    @GetMapping("/api/sprints/{sprintId}/statistics")
    public SprintStatisticsResponse getStatistics(
            @PathVariable UUID sprintId,
            @CurrentUser UserPrincipal principal) {
        return sprintService.getStatistics(sprintId, principal.id());
    }

    @GetMapping("/api/sprints/{sprintId}/board")
    public SprintBoardResponse getSprintBoard(
            @PathVariable UUID sprintId,
            @CurrentUser UserPrincipal principal) {
        return sprintService.getSprintBoard(sprintId, principal.id());
    }

    @GetMapping("/api/boards/{boardId}/backlog")
    public List<CardResponse> getBacklog(
            @PathVariable UUID boardId,
            @CurrentUser UserPrincipal principal) {
        return sprintService.getBacklog(boardId, principal.id());
    }
}
