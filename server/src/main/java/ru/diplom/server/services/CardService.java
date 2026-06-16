package ru.diplom.server.services;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.diplom.server.dto.card.*;
import ru.diplom.server.exceptions.ConflictException;
import ru.diplom.server.exceptions.ForbiddenException;
import ru.diplom.server.exceptions.ResourceNotFoundException;
import ru.diplom.server.models.*;
import ru.diplom.server.models.enums.SprintStatus;
import ru.diplom.server.models.enums.BoardRole;
import ru.diplom.server.models.enums.UserRole;
import ru.diplom.server.repositories.BoardMemberRepository;
import ru.diplom.server.mappers.CardMapper;
import ru.diplom.server.models.enums.ActivityAction;
import ru.diplom.server.repositories.BoardColumnRepository;
import ru.diplom.server.repositories.CardRepository;
import ru.diplom.server.repositories.LabelRepository;
import ru.diplom.server.repositories.SprintRepository;
import ru.diplom.server.repositories.UserRepository;
import ru.diplom.server.websocket.events.CardCreatedEvent;
import ru.diplom.server.websocket.events.CardDeletedEvent;
import ru.diplom.server.websocket.events.CardMovedEvent;
import ru.diplom.server.websocket.events.CardUpdatedEvent;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CardService {

    private final CardRepository cardRepository;
    private final BoardColumnRepository boardColumnRepository;
    private final UserRepository userRepository;
    private final LabelRepository labelRepository;
    private final SprintRepository sprintRepository;
    private final BoardMemberRepository boardMemberRepository;
    private final BoardService boardService;
    private final ActivityService activityService;
    private final CardMapper cardMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public CardResponse createCard(UUID columnId, CreateCardRequest request, UUID userId) {
        BoardColumnEntity column = findColumn(columnId);
        UUID boardId = column.getBoard().getId();
        boardService.checkMembership(boardId, userId);

        double position = cardRepository.findMaxPositionByColumnId(columnId)
                .map(max -> max + 1.0)
                .orElse(1.0);

        CardEntity card = new CardEntity();
        card.setColumn(column);
        card.setTitle(request.title());
        card.setDescription(request.description());
        card.setPosition(position);
        card.setPriority(request.priority() != null ? request.priority() : ru.diplom.server.models.enums.Priority.MEDIUM);
        card.setDueDate(request.dueDate());
        card.setCreatedBy(userRepository.getReferenceById(userId));
        if (request.assigneeId() != null) {
            card.setAssignee(userRepository.getReferenceById(request.assigneeId()));
        }
        if (!Boolean.TRUE.equals(request.keepInBacklog())) {
            sprintRepository.findByBoardIdAndStatus(boardId, SprintStatus.ACTIVE)
                    .ifPresent(card::setSprint);
        }
        cardRepository.save(card);

        activityService.logActivity(boardId, userId, ActivityAction.CARD_CREATED, "CARD", card.getId(), request.title());
        CardResponse response = cardMapper.toResponse(card);
        eventPublisher.publishEvent(new CardCreatedEvent(this, boardId, userId, response));
        return response;
    }

    public List<AssignedCardResponse> getMyAssignedCards(UUID userId) {
        return cardRepository.findByAssigneeIdWithDetails(userId).stream()
                .map(this::toAssignedResponse)
                .toList();
    }

    public List<AssignedCardResponse> getMyTesterCards(UUID userId) {
        return cardRepository.findByTesterIdWithDetails(userId).stream()
                .map(this::toAssignedResponse)
                .toList();
    }

    private AssignedCardResponse toAssignedResponse(CardEntity card) {
        BoardColumnEntity col = card.getColumn();
        return new AssignedCardResponse(
                cardMapper.toResponse(card),
                col.getBoard().getId(),
                col.getBoard().getName(),
                col.getId(),
                col.getName(),
                col.getPosition()
        );
    }

    public CardDetailResponse getCardDetail(UUID cardId, UUID userId) {
        CardEntity card = findCard(cardId);
        UUID boardId = card.getColumn().getBoard().getId();
        boardService.checkMembership(boardId, userId);
        return cardMapper.toDetailResponse(card);
    }

    @Transactional
    public CardResponse updateCard(UUID cardId, UpdateCardRequest request, UUID userId) {
        CardEntity card = findCard(cardId);
        UUID boardId = card.getColumn().getBoard().getId();
        boardService.checkMembership(boardId, userId);

        if (!card.getVersion().equals(request.version())) {
            throw new ConflictException("Card was modified by another user. Please refresh and try again.");
        }

        try {
            if (request.title() != null) card.setTitle(request.title());
            if (request.description() != null) card.setDescription(request.description());
            if (request.priority() != null) card.setPriority(request.priority());
            if (request.dueDate() != null) card.setDueDate(request.dueDate());
            if (request.assigneeId() != null) {
                card.setAssignee(userRepository.getReferenceById(request.assigneeId()));
            }
            if (request.testerId() != null) {
                card.setTester(userRepository.getReferenceById(request.testerId()));
            }
            if (request.storyPoints() != null) {
                card.setStoryPoints(request.storyPoints() > 0 ? request.storyPoints() : null);
            }
            if (request.sprintId() != null) {
                card.setSprint(sprintRepository.getReferenceById(request.sprintId()));
            }
            CardEntity saved = cardRepository.save(card);
            activityService.logActivity(boardId, userId, ActivityAction.CARD_UPDATED, "CARD", cardId, null);
            CardResponse response = cardMapper.toResponse(saved);
            eventPublisher.publishEvent(new CardUpdatedEvent(this, boardId, userId, response));
            return response;
        } catch (ObjectOptimisticLockingFailureException e) {
            throw new ConflictException("Card was modified by another user. Please refresh and try again.");
        }
    }

    @Transactional
    public CardResponse moveCard(UUID cardId, MoveCardRequest request, UUID userId) {
        CardEntity card = findCard(cardId);
        UUID boardId = card.getColumn().getBoard().getId();
        boardService.checkMembership(boardId, userId);

        if (isTestingColumn(card.getColumn().getName())) {
            checkCanMoveFromTestingColumn(card, boardId, userId);
        }

        BoardColumnEntity targetColumn = findColumn(request.targetColumnId());
        card.setColumn(targetColumn);
        card.setPosition(request.targetPosition());

        CardEntity saved = cardRepository.save(card);
        activityService.logActivity(boardId, userId, ActivityAction.CARD_MOVED, "CARD", cardId, null);
        CardResponse response = cardMapper.toResponse(saved);
        eventPublisher.publishEvent(new CardMovedEvent(this, boardId, userId, response));
        return response;
    }

    private boolean isTestingColumn(String name) {
        if (name == null) return false;
        String lower = name.toLowerCase();
        return lower.contains("тестирован");
    }

    private void checkCanMoveFromTestingColumn(CardEntity card, UUID boardId, UUID userId) {
        UserEntity user = userRepository.findById(userId).orElseThrow();
        if (user.getRole() == UserRole.ADMIN) return;
        if (card.getTester() != null && card.getTester().getId().equals(userId)) return;
        BoardMemberEntity member = boardMemberRepository.findByBoardIdAndUserId(boardId, userId)
                .orElseThrow(() -> new ForbiddenException("Not a board member"));
        BoardRole role = member.getRole();
        if (role == BoardRole.OWNER || role == BoardRole.EDITOR) return;
        throw new ForbiddenException("Only admin, board owner, editor or assigned tester can move cards from testing columns");
    }

    @Transactional
    public void deleteCard(UUID cardId, UUID userId) {
        CardEntity card = findCard(cardId);
        UUID boardId = card.getColumn().getBoard().getId();
        boardService.checkMembership(boardId, userId);

        activityService.logActivity(boardId, userId, ActivityAction.CARD_DELETED, "CARD", cardId, card.getTitle());
        cardRepository.delete(card);
        eventPublisher.publishEvent(new CardDeletedEvent(this, boardId, userId, cardId));
    }

    @Transactional
    public CardResponse addLabel(UUID cardId, UUID labelId, UUID userId) {
        CardEntity card = findCard(cardId);
        boardService.checkMembership(card.getColumn().getBoard().getId(), userId);

        LabelEntity label = labelRepository.findById(labelId)
                .orElseThrow(() -> new ResourceNotFoundException("Label not found: " + labelId));
        card.getLabels().add(label);
        return cardMapper.toResponse(cardRepository.save(card));
    }

    @Transactional
    public CardResponse removeLabel(UUID cardId, UUID labelId, UUID userId) {
        CardEntity card = findCard(cardId);
        boardService.checkMembership(card.getColumn().getBoard().getId(), userId);

        card.getLabels().removeIf(l -> l.getId().equals(labelId));
        return cardMapper.toResponse(cardRepository.save(card));
    }

    private CardEntity findCard(UUID cardId) {
        return cardRepository.findById(cardId)
                .orElseThrow(() -> new ResourceNotFoundException("Card not found: " + cardId));
    }

    private BoardColumnEntity findColumn(UUID columnId) {
        return boardColumnRepository.findById(columnId)
                .orElseThrow(() -> new ResourceNotFoundException("Column not found: " + columnId));
    }
}
