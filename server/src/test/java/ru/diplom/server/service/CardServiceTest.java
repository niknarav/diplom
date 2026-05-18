package ru.diplom.server.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import ru.diplom.server.dto.card.CreateCardRequest;
import ru.diplom.server.dto.card.MoveCardRequest;
import ru.diplom.server.dto.card.UpdateCardRequest;
import ru.diplom.server.exceptions.ConflictException;
import ru.diplom.server.mappers.CardMapper;
import ru.diplom.server.models.*;
import ru.diplom.server.models.enums.BoardRole;
import ru.diplom.server.models.BoardMemberEntity;
import ru.diplom.server.repositories.*;
import ru.diplom.server.services.ActivityService;
import ru.diplom.server.services.BoardService;
import ru.diplom.server.services.CardService;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CardServiceTest {

    @Mock CardRepository cardRepository;
    @Mock BoardColumnRepository boardColumnRepository;
    @Mock UserRepository userRepository;
    @Mock LabelRepository labelRepository;
    @Mock BoardMemberRepository boardMemberRepository;
    @Mock BoardService boardService;
    @Mock ActivityService activityService;
    @Mock SprintRepository sprintRepository;
    @Mock CardMapper cardMapper;
    @Mock ApplicationEventPublisher eventPublisher;

    @InjectMocks CardService cardService;

    @Test
    void createCard_positionIsMaxPlusOne() {
        UUID columnId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        BoardEntity board = new BoardEntity();
        board.setId(UUID.randomUUID());

        BoardColumnEntity column = new BoardColumnEntity();
        column.setId(columnId);
        column.setBoard(board);

        BoardMemberEntity membership = new BoardMemberEntity();
        membership.setRole(BoardRole.EDITOR);

        when(boardColumnRepository.findById(columnId)).thenReturn(Optional.of(column));
        when(cardRepository.findMaxPositionByColumnId(columnId)).thenReturn(Optional.of(3.0));
        when(userRepository.getReferenceById(userId)).thenReturn(new UserEntity());
        when(cardRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        cardService.createCard(columnId, new CreateCardRequest("Card", null, null, null, null), userId);

        verify(cardRepository).save(argThat(card -> ((CardEntity) card).getPosition() == 4.0));
    }

    @Test
    void moveCard_updatesColumnAndPosition() {
        UUID cardId = UUID.randomUUID();
        UUID targetColumnId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        BoardEntity board = new BoardEntity();
        board.setId(UUID.randomUUID());

        BoardColumnEntity originalColumn = new BoardColumnEntity();
        originalColumn.setBoard(board);

        BoardColumnEntity targetColumn = new BoardColumnEntity();
        targetColumn.setId(targetColumnId);
        targetColumn.setBoard(board);

        CardEntity card = new CardEntity();
        card.setId(cardId);
        card.setVersion(0L);
        card.setColumn(originalColumn);
        card.setPosition(1.0);

        BoardMemberEntity membership = new BoardMemberEntity();
        membership.setRole(BoardRole.OWNER);

        when(cardRepository.findById(cardId)).thenReturn(Optional.of(card));
        when(boardColumnRepository.findById(targetColumnId)).thenReturn(Optional.of(targetColumn));
        when(cardRepository.save(any())).thenReturn(card);
        doNothing().when(boardService).checkMembership(any(), any());
        when(boardMemberRepository.findByBoardIdAndUserId(any(), any())).thenReturn(Optional.of(membership));

        cardService.moveCard(cardId, new MoveCardRequest(targetColumnId, 5.0), userId);

        assertThat(card.getColumn()).isEqualTo(targetColumn);
        assertThat(card.getPosition()).isEqualTo(5.0);
    }

    @Test
    void updateCard_optimisticLockConflict_throwsConflictException() {
        UUID cardId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        BoardEntity board = new BoardEntity();
        board.setId(UUID.randomUUID());

        BoardColumnEntity column = new BoardColumnEntity();
        column.setBoard(board);

        CardEntity card = new CardEntity();
        card.setId(cardId);
        card.setVersion(2L);
        card.setColumn(column);

        when(cardRepository.findById(cardId)).thenReturn(Optional.of(card));
        doNothing().when(boardService).checkMembership(any(), any());

        assertThatThrownBy(() -> cardService.updateCard(cardId,
                new UpdateCardRequest(null, null, null, null, null, null, 1L, null, null), userId))
                .isInstanceOf(ConflictException.class);
    }
}
