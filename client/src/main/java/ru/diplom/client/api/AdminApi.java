package ru.diplom.client.api;

import com.fasterxml.jackson.core.type.TypeReference;
import ru.diplom.client.model.UserRole;
import ru.diplom.client.model.admin.CreateUserRequest;
import ru.diplom.client.model.auth.UserResponse;

import java.util.List;
import java.util.UUID;

public class AdminApi {

    private static final TypeReference<List<UserResponse>> LIST = new TypeReference<>() {};

    private final ApiClient api;

    public AdminApi(ApiClient api) {
        this.api = api;
    }

    public UserResponse createUser(String username, String email, String password,
                                   String displayName, UserRole role) {
        return api.post("/api/admin/users",
                new CreateUserRequest(username, email, password, displayName, role),
                UserResponse.class);
    }

    public List<UserResponse> listUsers() {
        return api.get("/api/admin/users", LIST);
    }

    /** Список всех пользователей системы — доступен любому авторизованному пользователю. */
    public List<UserResponse> getUsers() {
        return api.get("/api/users", LIST);
    }

    public void deleteUser(UUID id) {
        api.delete("/api/admin/users/" + id);
    }
}
