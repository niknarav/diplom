package ru.diplom.server.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.diplom.server.dto.column.ColumnResponse;
import ru.diplom.server.dto.sprint.*;
import ru.diplom.server.exceptions.ConflictException;
import ru.diplom.server.exceptions.ForbiddenException;
import ru.diplom.server.exceptions.ResourceNotFoundException;
import ru.diplom.server.mappers.CardMapper;
import ru.diplom.server.mappers.SprintMapper;
import ru.diplom.server.models.BoardEntity;
import ru.diplom.server.models.CardEntity;
import ru.diplom.server.models.SprintEntity;
import ru.diplom.server.models.enums.ActivityAction;
import ru.diplom.server.models.enums.SprintStatus;
import ru.diplom.server.repositories.BoardColumnRepository;
import ru.diplom.server.repositories.BoardRepository;
import ru.diplom.server.repositories.CardRepository;
import ru.diplom.server.repositories.SprintRepository;

import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SprintService {

    private final SprintRepository sprintRepository;
    private final BoardRepository boardRepository;
    private final BoardColumnRepository boardColumnRepository;
    private final CardRepository cardRepository;
    private final BoardService boardService;
    private final ActivityService activityService;
    private final SprintMapper sprintMapper;
    private final CardMapper cardMapper;

    public List<SprintResponse> getSprints(UUID boardId, UUID userId) {
        boardService.checkMembership(boardId, userId);
        return sprintRepository.findByBoardIdOrderByCreatedAtDesc(boardId)
                .stream()
                .map(sprintMapper::toResponse)
                .toList();
    }

    public List<SprintResponse> getActiveSprints(UUID userId) {
        return boardRepository.findAllByMembersUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .flatMap(board -> sprintRepository
                        .findByBoardIdAndStatus(board.getId(), SprintStatus.ACTIVE)
                        .stream())
                .map(sprintMapper::toResponse)
                .toList();
    }

    public SprintBoardResponse getSprintBoard(UUID sprintId, UUID userId) {
        SprintEntity sprint = findSprint(sprintId);
        UUID boardId = sprint.getBoard().getId();
        boardService.checkMembership(boardId, userId);

        Map<UUID, List<CardEntity>> cardsByCol = cardRepository.findBySprintId(sprintId)
                .stream()
                .collect(Collectors.groupingBy(c -> c.getColumn().getId()));

        List<ColumnResponse> columns = boardColumnRepository
                .findAllByBoardIdOrderByPositionAsc(boardId)
                .stream()
                .map(col -> {
                    var colCards = cardsByCol.getOrDefault(col.getId(), List.of())
                            .stream()
                            .sorted(Comparator.comparingDouble(CardEntity::getPosition))
                            .map(cardMapper::toResponse)
                            .toList();
                    return new ColumnResponse(col.getId(), col.getName(), col.getPosition(),
                            col.getWipLimit(), col.getCreatedAt(), colCards);
                })
                .toList();

        return new SprintBoardResponse(boardId, sprint.getBoard().getName(),
                sprint.getId(), sprint.getName(), sprint.getStatus(), columns);
    }

    @Transactional
    public SprintResponse createSprint(UUID boardId, CreateSprintRequest request, UUID userId) {
        boardService.checkMembership(boardId, userId);

        BoardEntity board = boardRepository.findById(boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Board not found: " + boardId));

        SprintEntity sprint = new SprintEntity();
        sprint.setBoard(board);
        sprint.setName(request.name());
        sprint.setGoal(request.goal());
        sprint.setStartDate(request.startDate());
        sprint.setEndDate(request.endDate());
        sprintRepository.save(sprint);

        activityService.logActivity(boardId, userId, ActivityAction.SPRINT_CREATED, "SPRINT", sprint.getId(), request.name());
        return sprintMapper.toResponse(sprint);
    }

    @Transactional
    public SprintResponse updateSprint(UUID sprintId, UpdateSprintRequest request, UUID userId) {
        SprintEntity sprint = findSprint(sprintId);
        boardService.checkMembership(sprint.getBoard().getId(), userId);

        if (sprint.getStatus() == SprintStatus.COMPLETED) {
            throw new ForbiddenException("Cannot edit a completed sprint");
        }
        if (request.name() != null) sprint.setName(request.name());
        if (request.goal() != null) sprint.setGoal(request.goal());
        if (request.startDate() != null) sprint.setStartDate(request.startDate());
        if (request.endDate() != null) sprint.setEndDate(request.endDate());
        return sprintMapper.toResponse(sprintRepository.save(sprint));
    }

    @Transactional
    public SprintResponse startSprint(UUID sprintId, UUID userId) {
        SprintEntity sprint = findSprint(sprintId);
        UUID boardId = sprint.getBoard().getId();
        boardService.checkMembership(boardId, userId);

        if (sprint.getStatus() != SprintStatus.PLANNING) {
            throw new ConflictException("Only a sprint in PLANNING status can be started");
        }
        if (sprintRepository.existsByBoardIdAndStatus(boardId, SprintStatus.ACTIVE)) {
            throw new ConflictException("There is already an active sprint on this board");
        }
        sprint.setStatus(SprintStatus.ACTIVE);

        activityService.logActivity(boardId, userId, ActivityAction.SPRINT_STARTED, "SPRINT", sprintId, sprint.getName());
        return sprintMapper.toResponse(sprintRepository.save(sprint));
    }

    @Transactional
    public CompleteSprintResponse completeSprint(UUID sprintId, UUID userId) {
        SprintEntity sprint = findSprint(sprintId);
        UUID boardId = sprint.getBoard().getId();
        boardService.checkMembership(boardId, userId);

        if (sprint.getStatus() != SprintStatus.ACTIVE) {
            throw new ConflictException("Only an ACTIVE sprint can be completed");
        }

        // Mark sprint completed
        sprint.setStatus(SprintStatus.COMPLETED);
        sprintRepository.save(sprint);

        // Split cards: done vs incomplete
        var allCards = cardRepository.findBySprintId(sprintId);
        var incompleteCards = allCards.stream()
                .filter(c -> !isDoneColumn(c.getColumn().getName()))
                .toList();

        // Move incomplete cards to backlog (no sprint)
        incompleteCards.forEach(c -> c.setSprint(null));

        activityService.logActivity(boardId, userId, ActivityAction.SPRINT_COMPLETED, "SPRINT", sprintId, sprint.getName());

        return new CompleteSprintResponse(sprintMapper.toResponse(sprint), null);
    }

    @Transactional
    public void deleteSprint(UUID sprintId, UUID userId) {
        SprintEntity sprint = findSprint(sprintId);
        UUID boardId = sprint.getBoard().getId();
        boardService.checkMembership(boardId, userId);

        if (sprint.getStatus() == SprintStatus.ACTIVE) {
            throw new ConflictException("Cannot delete an active sprint");
        }
        cardRepository.findBySprintId(sprintId).forEach(c -> c.setSprint(null));
        activityService.logActivity(boardId, userId, ActivityAction.SPRINT_DELETED, "SPRINT", sprintId, sprint.getName());
        sprintRepository.delete(sprint);
    }

    public SprintStatisticsResponse getStatistics(UUID sprintId, UUID userId) {
        SprintEntity sprint = findSprint(sprintId);
        boardService.checkMembership(sprint.getBoard().getId(), userId);

        var cards = cardRepository.findBySprintId(sprintId);
        int totalPoints = cards.stream()
                .mapToInt(c -> c.getStoryPoints() != null ? c.getStoryPoints() : 0)
                .sum();

        var completed = cards.stream().filter(c -> isDoneColumn(c.getColumn().getName())).toList();
        int completedPoints = completed.stream()
                .mapToInt(c -> c.getStoryPoints() != null ? c.getStoryPoints() : 0)
                .sum();

        return new SprintStatisticsResponse(sprintId, cards.size(), completed.size(),
                totalPoints, completedPoints, totalPoints - completedPoints);
    }

    public List<ru.diplom.server.dto.card.CardResponse> getBacklog(UUID boardId, UUID userId) {
        boardService.checkMembership(boardId, userId);
        return cardRepository.findBacklogByBoardId(boardId).stream()
                .map(cardMapper::toResponse)
                .toList();
    }

    private static boolean isDoneColumn(String name) {
        if (name == null) return false;
        String n = name.toLowerCase();
        return n.contains("готово") || n.contains("done") || n.contains("закрыт") || n.contains("завершён");
    }

    private SprintEntity findSprint(UUID sprintId) {
        return sprintRepository.findById(sprintId)
                .orElseThrow(() -> new ResourceNotFoundException("Sprint not found: " + sprintId));
    }
}
