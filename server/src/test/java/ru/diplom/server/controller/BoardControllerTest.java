package ru.diplom.server.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.*;
import ru.diplom.server.BaseIntegrationTest;
import ru.diplom.server.dto.auth.AuthResponse;
import ru.diplom.server.dto.board.*;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class BoardControllerTest extends BaseIntegrationTest {

    @Test
    void createBoard_success_returns201() {
        AuthResponse auth = registerAndLogin("boardowner", "boardowner@mail.com", "pass123");
        HttpHeaders headers = authHeaders(auth.accessToken());

        CreateBoardRequest request = new CreateBoardRequest("Test Board", "Description");
        ResponseEntity<BoardResponse> response = restTemplate.exchange(
                "/api/boards", HttpMethod.POST,
                new HttpEntity<>(request, headers), BoardResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().name()).isEqualTo("Test Board");
        assertThat(response.getBody().owner().username()).isEqualTo("boardowner");
    }

    @Test
    void getBoards_returnsList() {
        AuthResponse auth = registerAndLogin("listboards", "listboards@mail.com", "pass123");
        HttpHeaders headers = authHeaders(auth.accessToken());

        restTemplate.exchange("/api/boards", HttpMethod.POST,
                new HttpEntity<>(new CreateBoardRequest("Board A", null), headers), BoardResponse.class);

        ResponseEntity<BoardResponse[]> response = restTemplate.exchange(
                "/api/boards", HttpMethod.GET,
                new HttpEntity<>(headers), BoardResponse[].class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotEmpty();
    }

    @Test
    void getBoardDetail_nonMember_returns403() {
        AuthResponse owner = registerAndLogin("owner403", "owner403@mail.com", "pass123");
        AuthResponse other = registerAndLogin("other403", "other403@mail.com", "pass123");

        ResponseEntity<BoardResponse> created = restTemplate.exchange("/api/boards", HttpMethod.POST,
                new HttpEntity<>(new CreateBoardRequest("Private Board", null), authHeaders(owner.accessToken())),
                BoardResponse.class);

        UUID boardId = created.getBody().id();

        ResponseEntity<String> response = restTemplate.exchange(
                "/api/boards/" + boardId, HttpMethod.GET,
                new HttpEntity<>(authHeaders(other.accessToken())), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void addMember_byOwner_returns201() {
        AuthResponse owner = registerAndLogin("addmemberowner", "addmemberowner@mail.com", "pass123");
        AuthResponse newMember = registerAndLogin("newmember", "newmember@mail.com", "pass123");

        ResponseEntity<BoardResponse> created = restTemplate.exchange("/api/boards", HttpMethod.POST,
                new HttpEntity<>(new CreateBoardRequest("Team Board", null), authHeaders(owner.accessToken())),
                BoardResponse.class);

        UUID boardId = created.getBody().id();
        AddMemberRequest addRequest = new AddMemberRequest("newmember@mail.com",
                ru.diplom.server.models.enums.BoardRole.EDITOR);

        ResponseEntity<BoardMemberResponse> response = restTemplate.exchange(
                "/api/boards/" + boardId + "/members", HttpMethod.POST,
                new HttpEntity<>(addRequest, authHeaders(owner.accessToken())), BoardMemberResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().user().username()).isEqualTo("newmember");
    }

    @Test
    void deleteBoard_byNonOwner_returns403() {
        AuthResponse owner = registerAndLogin("delowner", "delowner@mail.com", "pass123");
        AuthResponse editor = registerAndLogin("deleditor", "deleditor@mail.com", "pass123");

        ResponseEntity<BoardResponse> created = restTemplate.exchange("/api/boards", HttpMethod.POST,
                new HttpEntity<>(new CreateBoardRequest("Delete Test", null), authHeaders(owner.accessToken())),
                BoardResponse.class);

        UUID boardId = created.getBody().id();
        restTemplate.exchange("/api/boards/" + boardId + "/members", HttpMethod.POST,
                new HttpEntity<>(new AddMemberRequest("deleditor@mail.com",
                        ru.diplom.server.models.enums.BoardRole.EDITOR), authHeaders(owner.accessToken())),
                BoardMemberResponse.class);

        ResponseEntity<String> deleteResponse = restTemplate.exchange(
                "/api/boards/" + boardId, HttpMethod.DELETE,
                new HttpEntity<>(authHeaders(editor.accessToken())), String.class);

        assertThat(deleteResponse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
}
