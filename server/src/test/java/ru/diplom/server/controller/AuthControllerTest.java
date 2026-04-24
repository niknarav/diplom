package ru.diplom.server.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.*;
import ru.diplom.server.BaseIntegrationTest;
import ru.diplom.server.dto.auth.*;

import static org.assertj.core.api.Assertions.assertThat;

class AuthControllerTest extends BaseIntegrationTest {

    @Test
    void login_success_returns200() {
        registerAndLogin("logintest_" + System.nanoTime(), "login_" + System.nanoTime() + "@mail.com", "pass123");

        ResponseEntity<AuthResponse> response = restTemplate.postForEntity("/api/auth/login",
                new LoginRequest(ADMIN_USERNAME, ADMIN_PASSWORD), AuthResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().accessToken()).isNotBlank();
    }

    @Test
    void login_wrongPassword_returns401() {
        ResponseEntity<String> response = restTemplate.postForEntity("/api/auth/login",
                new LoginRequest(ADMIN_USERNAME, "wrongpassword"), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void refresh_success_returns200() {
        AuthResponse auth = registerAndLogin("refreshtest_" + System.nanoTime(), "refresh_" + System.nanoTime() + "@mail.com", "pass123");

        ResponseEntity<AuthResponse> response = restTemplate.postForEntity("/api/auth/refresh",
                new RefreshRequest(auth.refreshToken()), AuthResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().accessToken()).isNotBlank();
    }

    @Test
    void protectedEndpoint_withoutToken_returns401() {
        ResponseEntity<String> response = restTemplate.getForEntity("/api/boards", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void me_returnsCurrentUser() {
        AuthResponse auth = adminLogin();
        HttpEntity<Void> req = new HttpEntity<>(authHeaders(auth.accessToken()));

        ResponseEntity<UserResponse> response = restTemplate.exchange(
                "/api/auth/me", HttpMethod.GET, req, UserResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().username()).isEqualTo(ADMIN_USERNAME);
    }
}
