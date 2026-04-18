package ru.diplom.server.mappers;

import org.mapstruct.Mapper;
import ru.diplom.server.dto.auth.UserResponse;
import ru.diplom.server.models.UserEntity;

@Mapper(componentModel = "spring")
public interface UserMapper {

    UserResponse toResponse(UserEntity entity);
}
