package ru.diplom.server.mappers;

import org.mapstruct.Mapper;
import ru.diplom.server.dto.board.BoardDetailResponse;
import ru.diplom.server.dto.board.BoardMemberResponse;
import ru.diplom.server.dto.board.BoardResponse;
import ru.diplom.server.models.BoardEntity;
import ru.diplom.server.models.BoardMemberEntity;

@Mapper(componentModel = "spring", uses = {UserMapper.class, BoardColumnMapper.class})
public interface BoardMapper {

    BoardResponse toResponse(BoardEntity entity);

    BoardDetailResponse toDetailResponse(BoardEntity entity);

    BoardMemberResponse toMemberResponse(BoardMemberEntity entity);
}
