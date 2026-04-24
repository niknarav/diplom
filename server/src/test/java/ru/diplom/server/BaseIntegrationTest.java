package ru.diplom.server;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.http.*;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import ru.diplom.server.dto.admin.CreateUserRequest;
import ru.diplom.server.dto.auth.AuthResponse;
import ru.diplom.server.dto.auth.LoginRequest;
import ru.diplom.server.dto.auth.UserResponse;
import ru.diplom.server.models.enums.UserRole;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
public abstract class BaseIntegrationTest {

    protected static final String ADMIN_USERNAME = "admin";
    protected static final String ADMIN_PASSWORD = "admin123";

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("kanban_test")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("app.bootstrap.admin.enabled", () -> "true");
        registry.add("app.bootstrap.admin.username", () -> ADMIN_USERNAME);
        registry.add("app.bootstrap.admin.email", () -> "admin@test.local");
        registry.add("app.bootstrap.admin.password", () -> ADMIN_PASSWORD);
        registry.add("app.bootstrap.admin.display-name", () -> "Test Admin");
    }

    @Autowired
    protected TestRestTemplate restTemplate;

    protected AuthResponse adminLogin() {
        ResponseEntity<AuthResponse> resp = restTemplate.postForEntity(
                "/api/auth/login", new LoginRequest(ADMIN_USERNAME, ADMIN_PASSWORD), AuthResponse.class);
        return resp.getBody();
    }

    protected AuthResponse registerAndLogin(String username, String email, String password) {
        AuthResponse admin = adminLogin();
        CreateUserRequest create = new CreateUserRequest(username, email, password, username, UserRole.USER);
        HttpHeaders adminHeaders = authHeaders(admin.accessToken());
        ResponseEntity<UserResponse> created = restTemplate.exchange(
                "/api/admin/users", HttpMethod.POST,
                new HttpEntity<>(create, adminHeaders), UserResponse.class);
        if (!created.getStatusCode().is2xxSuccessful()) {
            throw new IllegalStateException("Failed to create user: " + created.getStatusCode());
        }
        ResponseEntity<AuthResponse> login = restTemplate.postForEntity(
                "/api/auth/login", new LoginRequest(username, password), AuthResponse.class);
        return login.getBody();
    }

    protected HttpHeaders authHeaders(String accessToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Bearer " + accessToken);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }
}
