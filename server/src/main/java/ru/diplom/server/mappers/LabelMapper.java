package ru.diplom.server.mappers;

import org.mapstruct.Mapper;
import ru.diplom.server.dto.label.LabelResponse;
import ru.diplom.server.models.LabelEntity;

@Mapper(componentModel = "spring")
public interface LabelMapper {

    LabelResponse toResponse(LabelEntity entity);
}
