package ru.diplom.server.mappers;

import org.mapstruct.Mapper;
import ru.diplom.server.dto.column.ColumnResponse;
import ru.diplom.server.models.BoardColumnEntity;

@Mapper(componentModel = "spring", uses = {CardMapper.class})
public interface BoardColumnMapper {

    ColumnResponse toResponse(BoardColumnEntity entity);
}
