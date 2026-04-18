package ru.diplom.server.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.diplom.server.dto.comment.CommentResponse;
import ru.diplom.server.dto.comment.CreateCommentRequest;
import ru.diplom.server.dto.comment.UpdateCommentRequest;
import ru.diplom.server.exceptions.ForbiddenException;
import ru.diplom.server.exceptions.ResourceNotFoundException;
import ru.diplom.server.mappers.CommentMapper;
import ru.diplom.server.models.CardEntity;
import ru.diplom.server.models.CommentEntity;
import ru.diplom.server.models.enums.BoardRole;
import ru.diplom.server.repositories.CardRepository;
import ru.diplom.server.repositories.CommentRepository;
import ru.diplom.server.repositories.UserRepository;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CommentService {

    private final CommentRepository commentRepository;
    private final CardRepository cardRepository;
    private final UserRepository userRepository;
    private final BoardService boardService;
    private final CommentMapper commentMapper;

    @Transactional
    public CommentResponse addComment(UUID cardId, CreateCommentRequest request, UUID userId) {
        CardEntity card = findCard(cardId);
        UUID boardId = card.getColumn().getBoard().getId();
        boardService.checkMembership(boardId, userId);

        CommentEntity comment = new CommentEntity();
        comment.setCard(card);
        comment.setAuthor(userRepository.getReferenceById(userId));
        comment.setText(request.text());
        return commentMapper.toResponse(commentRepository.save(comment));
    }

    @Transactional
    public CommentResponse updateComment(UUID commentId, UpdateCommentRequest request, UUID userId) {
        CommentEntity comment = findComment(commentId);
        if (!comment.getAuthor().getId().equals(userId)) {
            throw new ForbiddenException("Only the author can edit a comment");
        }

        comment.setText(request.text());
        comment.setEditedAt(Instant.now());
        return commentMapper.toResponse(commentRepository.save(comment));
    }

    @Transactional
    public void deleteComment(UUID commentId, UUID userId) {
        CommentEntity comment = findComment(commentId);
        UUID boardId = comment.getCard().getColumn().getBoard().getId();

        boolean isAuthor = comment.getAuthor().getId().equals(userId);
        boolean isOwner = false;
        try {
            boardService.checkMembership(boardId, userId, BoardRole.OWNER);
            isOwner = true;
        } catch (Exception ignored) {}

        if (!isAuthor && !isOwner) {
            throw new ForbiddenException("Only the author or board owner can delete a comment");
        }

        commentRepository.delete(comment);
    }

    private CardEntity findCard(UUID cardId) {
        return cardRepository.findById(cardId)
                .orElseThrow(() -> new ResourceNotFoundException("Card not found: " + cardId));
    }

    private CommentEntity findComment(UUID commentId) {
        return commentRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment not found: " + commentId));
    }
}
