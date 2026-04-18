package ru.diplom.server.mappers;

import org.mapstruct.Mapper;
import ru.diplom.server.dto.activity.ActivityResponse;
import ru.diplom.server.models.ActivityEntity;

@Mapper(componentModel = "spring", uses = {UserMapper.class})
public interface ActivityMapper {

    ActivityResponse toResponse(ActivityEntity entity);
}
