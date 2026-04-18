package ru.diplom.server.mappers;

import org.mapstruct.Mapper;
import ru.diplom.server.dto.comment.CommentResponse;
import ru.diplom.server.models.CommentEntity;

@Mapper(componentModel = "spring", uses = {UserMapper.class})
public interface CommentMapper {

    CommentResponse toResponse(CommentEntity entity);
}
