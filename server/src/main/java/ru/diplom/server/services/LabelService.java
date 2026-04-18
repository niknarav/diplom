package ru.diplom.server.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.diplom.server.dto.label.CreateLabelRequest;
import ru.diplom.server.dto.label.LabelResponse;
import ru.diplom.server.exceptions.ConflictException;
import ru.diplom.server.exceptions.ResourceNotFoundException;
import ru.diplom.server.mappers.LabelMapper;
import ru.diplom.server.models.LabelEntity;
import ru.diplom.server.repositories.BoardRepository;
import ru.diplom.server.repositories.LabelRepository;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LabelService {

    private final LabelRepository labelRepository;
    private final BoardRepository boardRepository;
    private final BoardService boardService;
    private final LabelMapper labelMapper;

    public List<LabelResponse> getBoardLabels(UUID boardId, UUID userId) {
        boardService.checkMembership(boardId, userId);
        return labelRepository.findAllByBoardId(boardId)
                .stream()
                .map(labelMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public LabelResponse createLabel(UUID boardId, CreateLabelRequest request, UUID userId) {
        boardService.checkMembership(boardId, userId);
        if (labelRepository.existsByBoardIdAndName(boardId, request.name())) {
            throw new ConflictException("Label with name '" + request.name() + "' already exists on this board");
        }

        LabelEntity label = new LabelEntity();
        label.setBoard(boardRepository.getReferenceById(boardId));
        label.setName(request.name());
        label.setColor(request.color());
        return labelMapper.toResponse(labelRepository.save(label));
    }

    @Transactional
    public void deleteLabel(UUID labelId, UUID userId) {
        LabelEntity label = labelRepository.findById(labelId)
                .orElseThrow(() -> new ResourceNotFoundException("Label not found: " + labelId));
        boardService.checkMembership(label.getBoard().getId(), userId);
        labelRepository.delete(label);
    }
}
