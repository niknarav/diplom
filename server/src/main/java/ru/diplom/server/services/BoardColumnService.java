package ru.diplom.server.services;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.diplom.server.dto.column.CreateColumnRequest;
import ru.diplom.server.dto.column.MoveColumnRequest;
import ru.diplom.server.dto.column.UpdateColumnRequest;
import ru.diplom.server.dto.column.ColumnResponse;
import ru.diplom.server.exceptions.ConflictException;
import ru.diplom.server.exceptions.ResourceNotFoundException;
import ru.diplom.server.mappers.BoardColumnMapper;
import ru.diplom.server.models.BoardColumnEntity;
import ru.diplom.server.models.enums.ActivityAction;
import ru.diplom.server.models.enums.BoardRole;
import ru.diplom.server.repositories.BoardColumnRepository;
import ru.diplom.server.repositories.BoardRepository;
import ru.diplom.server.websocket.events.ColumnCreatedEvent;
import ru.diplom.server.websocket.events.ColumnDeletedEvent;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BoardColumnService {

    private final BoardColumnRepository boardColumnRepository;
    private final BoardRepository boardRepository;
    private final BoardService boardService;
    private final ActivityService activityService;
    private final BoardColumnMapper boardColumnMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public ColumnResponse createColumn(UUID boardId, CreateColumnRequest request, UUID userId) {
        boardService.checkMembership(boardId, userId, BoardRole.OWNER, BoardRole.EDITOR);

        double position = boardColumnRepository.findMaxPositionByBoardId(boardId)
                .map(max -> max + 1.0)
                .orElse(1.0);

        BoardColumnEntity column = new BoardColumnEntity();
        column.setBoard(boardRepository.getReferenceById(boardId));
        column.setName(request.name());
        column.setPosition(position);
        column.setWipLimit(request.wipLimit());
        boardColumnRepository.save(column);

        activityService.logActivity(boardId, userId, ActivityAction.COLUMN_CREATED, "COLUMN", column.getId(), request.name());
        ColumnResponse response = boardColumnMapper.toResponse(column);
        eventPublisher.publishEvent(new ColumnCreatedEvent(this, boardId, userId, response));
        return response;
    }

    @Transactional
    public ColumnResponse updateColumn(UUID columnId, UpdateColumnRequest request, UUID userId) {
        BoardColumnEntity column = findById(columnId);
        boardService.checkMembership(column.getBoard().getId(), userId, BoardRole.OWNER, BoardRole.EDITOR);

        if (request.name() != null) column.setName(request.name());
        if (request.wipLimit() != null) column.setWipLimit(request.wipLimit());

        return boardColumnMapper.toResponse(boardColumnRepository.save(column));
    }

    @Transactional
    public ColumnResponse moveColumn(UUID columnId, MoveColumnRequest request, UUID userId) {
        BoardColumnEntity column = findById(columnId);
        boardService.checkMembership(column.getBoard().getId(), userId, BoardRole.OWNER, BoardRole.EDITOR);

        column.setPosition(request.targetPosition());
        return boardColumnMapper.toResponse(boardColumnRepository.save(column));
    }

    @Transactional
    public void deleteColumn(UUID columnId, UUID userId) {
        BoardColumnEntity column = findById(columnId);
        UUID boardId = column.getBoard().getId();
        boardService.checkMembership(boardId, userId, BoardRole.OWNER, BoardRole.EDITOR);

        if (!column.getCards().isEmpty()) {
            throw new ConflictException("Cannot delete a column that contains cards");
        }

        activityService.logActivity(boardId, userId, ActivityAction.COLUMN_DELETED, "COLUMN", columnId, column.getName());
        boardColumnRepository.delete(column);
        eventPublisher.publishEvent(new ColumnDeletedEvent(this, boardId, userId, columnId));
    }

    private BoardColumnEntity findById(UUID columnId) {
        return boardColumnRepository.findById(columnId)
                .orElseThrow(() -> new ResourceNotFoundException("Column not found: " + columnId));
    }
}
