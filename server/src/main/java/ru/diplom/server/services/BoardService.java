package ru.diplom.server.services;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.diplom.server.dto.board.*;
import ru.diplom.server.dto.activity.ActivityResponse;
import ru.diplom.server.exceptions.ConflictException;
import ru.diplom.server.exceptions.ForbiddenException;
import ru.diplom.server.exceptions.ResourceNotFoundException;
import ru.diplom.server.dto.column.ColumnResponse;
import ru.diplom.server.mappers.BoardMapper;
import ru.diplom.server.mappers.CardMapper;
import ru.diplom.server.models.*;
import ru.diplom.server.models.enums.ActivityAction;
import ru.diplom.server.models.enums.BoardRole;
import ru.diplom.server.models.enums.SprintStatus;
import ru.diplom.server.models.enums.UserRole;
import ru.diplom.server.repositories.*;
import ru.diplom.server.websocket.events.MemberAddedEvent;
import ru.diplom.server.websocket.events.MemberRemovedEvent;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BoardService {

    private final BoardRepository boardRepository;
    private final BoardMemberRepository boardMemberRepository;
    private final BoardColumnRepository boardColumnRepository;
    private final UserRepository userRepository;
    private final ActivityService activityService;
    private final BoardMapper boardMapper;
    private final CardMapper cardMapper;
    private final CardRepository cardRepository;
    private final SprintRepository sprintRepository;
    private final ApplicationEventPublisher eventPublisher;

    public List<BoardResponse> getUserBoards(UUID userId) {
        UserEntity user = userRepository.findById(userId).orElseThrow();
        if (user.getRole() == UserRole.ADMIN) {
            return boardRepository.findAll().
                    stream().
                    map(boardMapper::toResponse)
                    .collect(Collectors.toList());
        }

        return boardRepository.findAllByMembersUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(boardMapper::toResponse)
                .collect(Collectors.toList());
    }

    public BoardDetailResponse getBoardDetail(UUID boardId, UUID userId) {
        checkMembership(boardId, userId);

        BoardEntity board = boardRepository.findWithMembersById(boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Board not found: " + boardId));

        // Карточки доски = только карточки активного спринта
        var activeSprint = sprintRepository.findByBoardIdAndStatus(boardId, SprintStatus.ACTIVE);
        Map<UUID, List<CardEntity>> cardsByCol = activeSprint
                .map(s -> cardRepository.findBySprintId(s.getId()).stream()
                        .collect(Collectors.groupingBy(c -> c.getColumn().getId())))
                .orElse(Map.of());

        List<ColumnResponse> columns = boardColumnRepository
                .findAllByBoardIdOrderByPositionAsc(boardId).stream()
                .map(col -> new ColumnResponse(
                        col.getId(), col.getName(), col.getPosition(), col.getWipLimit(), col.getCreatedAt(),
                        cardsByCol.getOrDefault(col.getId(), List.of()).stream()
                                .sorted(java.util.Comparator.comparingDouble(CardEntity::getPosition))
                                .map(cardMapper::toResponse)
                                .toList()))
                .toList();

        return new BoardDetailResponse(
                board.getId(), board.getName(), board.getDescription(),
                boardMapper.toResponse(board).owner(),
                board.getCreatedAt(), board.getUpdatedAt(),
                board.getMembers().stream().map(boardMapper::toMemberResponse).toList(),
                columns);
    }

    @Transactional
    public BoardResponse createBoard(CreateBoardRequest request, UUID userId) {
        UserEntity owner = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        BoardEntity board = new BoardEntity();
        board.setName(request.name());
        board.setDescription(request.description());
        board.setOwner(owner);
        boardRepository.save(board);

        BoardMemberEntity member = new BoardMemberEntity();
        member.setBoard(board);
        member.setUser(owner);
        member.setRole(BoardRole.OWNER);
        boardMemberRepository.save(member);

        createDefaultColumns(board);

        return boardMapper.toResponse(board);
    }

    @Transactional
    public BoardResponse updateBoard(UUID boardId, UpdateBoardRequest request, UUID userId) {
        checkMembership(boardId, userId, BoardRole.OWNER, BoardRole.EDITOR);
        BoardEntity board = boardRepository.findById(boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Board not found: " + boardId));

        if (request.name() != null) board.setName(request.name());
        if (request.description() != null) board.setDescription(request.description());

        activityService.logActivity(boardId, userId, ActivityAction.BOARD_UPDATED, "BOARD", boardId, null);
        return boardMapper.toResponse(boardRepository.save(board));
    }

    @Transactional
    public void deleteBoard(UUID boardId, UUID userId) {
        checkMembership(boardId, userId, BoardRole.OWNER);
        boardRepository.deleteById(boardId);
    }

    @Transactional
    public BoardMemberResponse addMember(UUID boardId, AddMemberRequest request, UUID userId) {
        checkMembership(boardId, userId, BoardRole.OWNER);
        if (request.role() == BoardRole.OWNER) {
            throw new ForbiddenException("Cannot assign OWNER role");
        }

        UserEntity targetUser = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + request.email()));

        if (boardMemberRepository.existsByBoardIdAndUserId(boardId, targetUser.getId())) {
            throw new ConflictException("User is already a member of this board");
        }

        BoardMemberEntity member = new BoardMemberEntity();
        member.setBoard(boardRepository.getReferenceById(boardId));
        member.setUser(targetUser);
        member.setRole(request.role());
        boardMemberRepository.save(member);

        activityService.logActivity(boardId, userId, ActivityAction.MEMBER_ADDED, "USER", targetUser.getId(), targetUser.getUsername());
        BoardMemberResponse response = boardMapper.toMemberResponse(member);
        eventPublisher.publishEvent(new MemberAddedEvent(this, boardId, userId, response));
        return response;
    }

    @Transactional
    public void removeMember(UUID boardId, UUID targetUserId, UUID userId) {
        checkMembership(boardId, userId, BoardRole.OWNER);
        BoardEntity board = boardRepository.findById(boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Board not found"));

        if (board.getOwner().getId().equals(targetUserId)) {
            throw new ForbiddenException("Cannot remove the board owner");
        }

        BoardMemberEntity member = boardMemberRepository.findByBoardIdAndUserId(boardId, targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found"));
        boardMemberRepository.delete(member);

        activityService.logActivity(boardId, userId, ActivityAction.MEMBER_REMOVED, "USER", targetUserId, null);
        eventPublisher.publishEvent(new MemberRemovedEvent(this, boardId, userId, targetUserId));
    }

    public List<ActivityResponse> getBoardActivity(UUID boardId, UUID userId, int limit) {
        checkMembership(boardId, userId);
        return activityService.getBoardActivity(boardId, userId, limit);
    }

    public void checkMembership(UUID boardId, UUID userId, BoardRole... allowedRoles) {
        UserEntity user = userRepository.findById(userId).orElseThrow();
        if (user.getRole() != UserRole.ADMIN) {
            BoardMemberEntity member = boardMemberRepository.findByBoardIdAndUserId(boardId, userId)
                    .orElseThrow(() -> new ForbiddenException("You are not a member of this board"));

            if (allowedRoles.length > 0) {
                boolean hasRole = false;
                for (BoardRole role : allowedRoles) {
                    if (member.getRole() == role) {
                        hasRole = true;
                        break;
                    }
                }
                if (!hasRole) {
                    throw new ForbiddenException("Insufficient permissions for this operation");
                }
            }
        }
    }

    private void createDefaultColumns(BoardEntity board) {
        String[] names = {
                "К выполнению",
                "В уточнении",
                "В работе",
                "Готов к Тестированию",
                "На тестировании",
                "На слиянии",
                "Готово"
        };
        for (int i = 0; i < names.length; i++) {
            BoardColumnEntity col = new BoardColumnEntity();
            col.setBoard(board);
            col.setName(names[i]);
            col.setPosition((i + 1) * 1024.0);
            boardColumnRepository.save(col);
        }
    }
}
