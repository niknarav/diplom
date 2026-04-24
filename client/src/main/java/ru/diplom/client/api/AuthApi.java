package ru.diplom.client.api;

import ru.diplom.client.model.auth.AuthResponse;
import ru.diplom.client.model.auth.LoginRequest;
import ru.diplom.client.model.auth.RefreshRequest;
import ru.diplom.client.model.auth.UserResponse;

public class AuthApi {

    private final ApiClient api;

    public AuthApi(ApiClient api) {
        this.api = api;
    }

    public AuthResponse login(String username, String password) {
        return api.postNoAuth("/api/auth/login",
                new LoginRequest(username, password),
                AuthResponse.class);
    }

    public AuthResponse refresh(String refreshToken) {
        return api.postNoAuth("/api/auth/refresh",
                new RefreshRequest(refreshToken),
                AuthResponse.class);
    }

    public void logout(String refreshToken) {
        api.postNoAuthVoid("/api/auth/logout", new RefreshRequest(refreshToken));
    }

    public UserResponse me() {
        return api.get("/api/auth/me", UserResponse.class);
    }
}
