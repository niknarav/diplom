package ru.diplom.server.mappers;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.diplom.server.dto.sprint.SprintResponse;
import ru.diplom.server.models.SprintEntity;

@Mapper(componentModel = "spring")
public interface SprintMapper {

    @Mapping(target = "boardId", source = "board.id")
    SprintResponse toResponse(SprintEntity entity);
}
