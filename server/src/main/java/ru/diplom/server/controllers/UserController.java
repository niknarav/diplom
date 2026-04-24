package ru.diplom.server.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.diplom.server.dto.auth.UserResponse;
import ru.diplom.server.services.AdminUserService;

import java.util.List;

/**
 * Публичный (для авторизованных пользователей) список пользователей системы.
 * Используется клиентом при добавлении участников на доску.
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "User listing for board member management")
public class UserController {

    private final AdminUserService adminUserService;

    @GetMapping
    @Operation(summary = "List all users (any authenticated user, used for member search)")
    public List<UserResponse> listUsers() {
        return adminUserService.listUsers();
    }
}
