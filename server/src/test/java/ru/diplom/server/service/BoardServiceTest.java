package ru.diplom.server.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import ru.diplom.server.dto.board.AddMemberRequest;
import ru.diplom.server.dto.board.CreateBoardRequest;
import ru.diplom.server.exceptions.ConflictException;
import ru.diplom.server.exceptions.ForbiddenException;
import ru.diplom.server.mappers.BoardMapper;
import ru.diplom.server.models.BoardEntity;
import ru.diplom.server.models.BoardMemberEntity;
import ru.diplom.server.models.UserEntity;
import ru.diplom.server.models.enums.BoardRole;
import ru.diplom.server.repositories.*;
import ru.diplom.server.services.ActivityService;
import ru.diplom.server.services.BoardService;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BoardServiceTest {

    @Mock BoardRepository boardRepository;
    @Mock BoardMemberRepository boardMemberRepository;
    @Mock BoardColumnRepository boardColumnRepository;
    @Mock UserRepository userRepository;
    @Mock ActivityService activityService;
    @Mock BoardMapper boardMapper;
    @Mock ApplicationEventPublisher eventPublisher;

    @InjectMocks BoardService boardService;

    @Test
    void createBoard_savesOwnerAsBoardMember() {
        UUID userId = UUID.randomUUID();
        UserEntity user = new UserEntity();
        user.setId(userId);
        user.setUsername("owner");

        BoardEntity board = new BoardEntity();
        board.setId(UUID.randomUUID());

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(boardRepository.save(any())).thenReturn(board);
        when(boardMemberRepository.save(any())).thenReturn(new BoardMemberEntity());
        when(boardColumnRepository.save(any())).thenReturn(null);

        boardService.createBoard(new CreateBoardRequest("My Board", null), userId);

        ArgumentCaptor<BoardMemberEntity> captor = ArgumentCaptor.forClass(BoardMemberEntity.class);
        verify(boardMemberRepository).save(captor.capture());
        assertThat(captor.getValue().getRole()).isEqualTo(BoardRole.OWNER);
    }

    @Test
    void createBoard_creates3DefaultColumns() {
        UUID userId = UUID.randomUUID();
        UserEntity user = new UserEntity();
        user.setId(userId);

        BoardEntity board = new BoardEntity();
        board.setId(UUID.randomUUID());

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(boardRepository.save(any())).thenReturn(board);
        when(boardMemberRepository.save(any())).thenReturn(new BoardMemberEntity());
        when(boardColumnRepository.save(any())).thenReturn(null);

        boardService.createBoard(new CreateBoardRequest("Board", null), userId);

        verify(boardColumnRepository, times(3)).save(any());
    }

    @Test
    void checkMembership_nonMember_throwsForbiddenException() {
        UUID boardId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        when(boardMemberRepository.findByBoardIdAndUserId(boardId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> boardService.checkMembership(boardId, userId))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void addMember_alreadyMember_throwsConflictException() {
        UUID boardId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();

        BoardMemberEntity ownerMember = new BoardMemberEntity();
        ownerMember.setRole(BoardRole.OWNER);

        UserEntity target = new UserEntity();
        target.setId(targetId);

        when(boardMemberRepository.findByBoardIdAndUserId(boardId, ownerId)).thenReturn(Optional.of(ownerMember));
        when(userRepository.findByEmail("target@mail.com")).thenReturn(Optional.of(target));
        when(boardMemberRepository.existsByBoardIdAndUserId(boardId, targetId)).thenReturn(true);

        assertThatThrownBy(() -> boardService.addMember(boardId,
                new AddMemberRequest("target@mail.com", BoardRole.EDITOR), ownerId))
                .isInstanceOf(ConflictException.class);
    }
}
