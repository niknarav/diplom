package ru.diplom.server.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.*;
import ru.diplom.server.BaseIntegrationTest;
import ru.diplom.server.dto.admin.CreateUserRequest;
import ru.diplom.server.dto.auth.AuthResponse;
import ru.diplom.server.dto.auth.UserResponse;
import ru.diplom.server.models.enums.UserRole;

import static org.assertj.core.api.Assertions.assertThat;

class AdminUserControllerTest extends BaseIntegrationTest {

    @Test
    void createUser_asAdmin_returns201() {
        AuthResponse admin = adminLogin();
        String uniq = String.valueOf(System.nanoTime());
        CreateUserRequest req = new CreateUserRequest(
                "newu_" + uniq, "newu_" + uniq + "@mail.com", "password123", "New User", UserRole.USER);

        ResponseEntity<UserResponse> resp = restTemplate.exchange(
                "/api/admin/users", HttpMethod.POST,
                new HttpEntity<>(req, authHeaders(admin.accessToken())), UserResponse.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(resp.getBody()).isNotNull();
        assertThat(resp.getBody().username()).isEqualTo(req.username());
        assertThat(resp.getBody().role()).isEqualTo(UserRole.USER);
    }

    @Test
    void createUser_asNonAdmin_returns403() {
        AuthResponse regular = registerAndLogin(
                "plain_" + System.nanoTime(), "plain_" + System.nanoTime() + "@mail.com", "pass123");
        CreateUserRequest req = new CreateUserRequest(
                "blocked_" + System.nanoTime(), "blocked_" + System.nanoTime() + "@mail.com",
                "password123", "Blocked", UserRole.USER);

        ResponseEntity<String> resp = restTemplate.exchange(
                "/api/admin/users", HttpMethod.POST,
                new HttpEntity<>(req, authHeaders(regular.accessToken())), String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void createUser_withoutAuth_returns401() {
        CreateUserRequest req = new CreateUserRequest(
                "noauth_" + System.nanoTime(), "noauth_" + System.nanoTime() + "@mail.com",
                "password123", "No Auth", UserRole.USER);

        ResponseEntity<String> resp = restTemplate.postForEntity("/api/admin/users", req, String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void createUser_duplicateUsername_returns409() {
        AuthResponse admin = adminLogin();
        String username = "dup_" + System.nanoTime();
        CreateUserRequest first = new CreateUserRequest(
                username, username + "_a@mail.com", "password123", "First", UserRole.USER);
        restTemplate.exchange("/api/admin/users", HttpMethod.POST,
                new HttpEntity<>(first, authHeaders(admin.accessToken())), UserResponse.class);

        CreateUserRequest dup = new CreateUserRequest(
                username, username + "_b@mail.com", "password123", "Second", UserRole.USER);
        ResponseEntity<String> resp = restTemplate.exchange(
                "/api/admin/users", HttpMethod.POST,
                new HttpEntity<>(dup, authHeaders(admin.accessToken())), String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void listUsers_asAdmin_returns200() {
        AuthResponse admin = adminLogin();

        ResponseEntity<UserResponse[]> resp = restTemplate.exchange(
                "/api/admin/users", HttpMethod.GET,
                new HttpEntity<>(authHeaders(admin.accessToken())), UserResponse[].class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).isNotNull();
    }
}
