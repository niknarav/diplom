package ru.diplom.client.session;

import ru.diplom.client.model.UserRole;
import ru.diplom.client.model.auth.AuthResponse;
import ru.diplom.client.model.auth.UserResponse;

/**
 * Состояние сессии текущего пользователя: токены + профиль.
 * Хранится в памяти; при перезапуске клиент требует логин снова.
 * Thread-safe: поля volatile, запись под монитором.
 */
public class Session {

    private volatile String accessToken;
    private volatile String refreshToken;
    private volatile UserResponse user;

    public synchronized void set(AuthResponse auth) {
        this.accessToken = auth.accessToken();
        this.refreshToken = auth.refreshToken();
        this.user = auth.user();
    }

    public synchronized void updateTokens(String accessToken, String refreshToken) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
    }

    public synchronized void setUser(UserResponse user) {
        this.user = user;
    }

    public synchronized void clear() {
        this.accessToken = null;
        this.refreshToken = null;
        this.user = null;
    }

    public String accessToken() {
        return accessToken;
    }

    public String refreshToken() {
        return refreshToken;
    }

    public UserResponse user() {
        return user;
    }

    public boolean isAuthenticated() {
        return accessToken != null && user != null;
    }

    public boolean isAdmin() {
        return user != null && user.role() == UserRole.ADMIN;
    }
}
