package ru.diplom.server.mappers;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.diplom.server.dto.card.CardDetailResponse;
import ru.diplom.server.dto.card.CardResponse;
import ru.diplom.server.models.CardEntity;

@Mapper(componentModel = "spring", uses = {UserMapper.class, LabelMapper.class, CommentMapper.class})
public interface CardMapper {

    @Mapping(target = "commentCount", expression = "java(entity.getComments() != null ? entity.getComments().size() : 0)")
    @Mapping(target = "sprintId", source = "sprint.id")
    CardResponse toResponse(CardEntity entity);

    @Mapping(target = "commentCount", expression = "java(entity.getComments() != null ? entity.getComments().size() : 0)")
    @Mapping(target = "sprintId", source = "sprint.id")
    @Mapping(target = "sprintName", source = "sprint.name")
    @Mapping(target = "columnId", source = "column.id")
    @Mapping(target = "columnName", source = "column.name")
    CardDetailResponse toDetailResponse(CardEntity entity);
}
