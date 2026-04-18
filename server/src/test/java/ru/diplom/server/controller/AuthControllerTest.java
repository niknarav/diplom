package ru.diplom.server.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.*;
import ru.diplom.server.BaseIntegrationTest;
import ru.diplom.server.dto.auth.*;

import static org.assertj.core.api.Assertions.assertThat;

class AuthControllerTest extends BaseIntegrationTest {

    @Test
    void register_success_returns201() {
        RegisterRequest request = new RegisterRequest("testuser1", "test1@mail.com", "password123", "Test User");
        ResponseEntity<AuthResponse> response = restTemplate.postForEntity("/api/auth/register", request, AuthResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().accessToken()).isNotBlank();
        assertThat(response.getBody().refreshToken()).isNotBlank();
        assertThat(response.getBody().user().username()).isEqualTo("testuser1");
    }

    @Test
    void register_duplicateUsername_returns409() {
        RegisterRequest request = new RegisterRequest("dupuser", "dup1@mail.com", "password123", "Dup");
        restTemplate.postForEntity("/api/auth/register", request, AuthResponse.class);

        RegisterRequest dup = new RegisterRequest("dupuser", "dup2@mail.com", "password123", "Dup2");
        ResponseEntity<String> response = restTemplate.postForEntity("/api/auth/register", dup, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void register_duplicateEmail_returns409() {
        RegisterRequest request = new RegisterRequest("emailuser1", "same@mail.com", "password123", "U1");
        restTemplate.postForEntity("/api/auth/register", request, AuthResponse.class);

        RegisterRequest dup = new RegisterRequest("emailuser2", "same@mail.com", "password123", "U2");
        ResponseEntity<String> response = restTemplate.postForEntity("/api/auth/register", dup, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void login_success_returns200() {
        restTemplate.postForEntity("/api/auth/register",
                new RegisterRequest("logintest", "login@mail.com", "pass123", "Login"), AuthResponse.class);

        ResponseEntity<AuthResponse> response = restTemplate.postForEntity("/api/auth/login",
                new LoginRequest("logintest", "pass123"), AuthResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().accessToken()).isNotBlank();
    }

    @Test
    void login_wrongPassword_returns401() {
        restTemplate.postForEntity("/api/auth/register",
                new RegisterRequest("wrongpass", "wrongpass@mail.com", "correct123", "WP"), AuthResponse.class);

        ResponseEntity<String> response = restTemplate.postForEntity("/api/auth/login",
                new LoginRequest("wrongpass", "wrongpassword"), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void refresh_success_returns200() {
        AuthResponse auth = registerAndLogin("refreshtest", "refresh@mail.com", "pass123");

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
}
