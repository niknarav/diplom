package ru.diplom.server.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.*;
import ru.diplom.server.BaseIntegrationTest;
import ru.diplom.server.dto.auth.AuthResponse;
import ru.diplom.server.dto.board.BoardDetailResponse;
import ru.diplom.server.dto.board.BoardResponse;
import ru.diplom.server.dto.board.CreateBoardRequest;
import ru.diplom.server.dto.card.*;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CardControllerTest extends BaseIntegrationTest {

    private AuthResponse auth;
    private UUID columnId;

    @BeforeEach
    void setUp() {
        auth = registerAndLogin("cardtest_" + System.nanoTime(), "cardtest_" + System.nanoTime() + "@mail.com", "pass123");
        HttpHeaders headers = authHeaders(auth.accessToken());

        ResponseEntity<BoardResponse> board = restTemplate.exchange("/api/boards", HttpMethod.POST,
                new HttpEntity<>(new CreateBoardRequest("Card Test Board", null), headers), BoardResponse.class);

        ResponseEntity<BoardDetailResponse> detail = restTemplate.exchange(
                "/api/boards/" + board.getBody().id(), HttpMethod.GET,
                new HttpEntity<>(headers), BoardDetailResponse.class);

        columnId = detail.getBody().columns().get(0).id();
    }

    @Test
    void createCard_success_returns201() {
        HttpHeaders headers = authHeaders(auth.accessToken());
        CreateCardRequest request = new CreateCardRequest("Test Card", "Description", null, null, null);

        ResponseEntity<CardResponse> response = restTemplate.exchange(
                "/api/columns/" + columnId + "/cards", HttpMethod.POST,
                new HttpEntity<>(request, headers), CardResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().title()).isEqualTo("Test Card");
        assertThat(response.getBody().position()).isEqualTo(1.0);
    }

    @Test
    void moveCard_success_returns200() {
        HttpHeaders headers = authHeaders(auth.accessToken());
        ResponseEntity<BoardDetailResponse> detail = restTemplate.exchange(
                "/api/boards/" + getBoardId(), HttpMethod.GET,
                new HttpEntity<>(headers), BoardDetailResponse.class);

        UUID targetColumnId = detail.getBody().columns().get(1).id();

        ResponseEntity<CardResponse> card = restTemplate.exchange(
                "/api/columns/" + columnId + "/cards", HttpMethod.POST,
                new HttpEntity<>(new CreateCardRequest("Move Me", null, null, null, null), headers),
                CardResponse.class);

        MoveCardRequest moveRequest = new MoveCardRequest(targetColumnId, 1.0);
        ResponseEntity<CardResponse> moved = restTemplate.exchange(
                "/api/cards/" + card.getBody().id() + "/move", HttpMethod.PATCH,
                new HttpEntity<>(moveRequest, headers), CardResponse.class);

        assertThat(moved.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void deleteCard_success_returns204() {
        HttpHeaders headers = authHeaders(auth.accessToken());
        ResponseEntity<CardResponse> card = restTemplate.exchange(
                "/api/columns/" + columnId + "/cards", HttpMethod.POST,
                new HttpEntity<>(new CreateCardRequest("Delete Me", null, null, null, null), headers),
                CardResponse.class);

        ResponseEntity<Void> response = restTemplate.exchange(
                "/api/cards/" + card.getBody().id(), HttpMethod.DELETE,
                new HttpEntity<>(headers), Void.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    private UUID getBoardId() {
        HttpHeaders headers = authHeaders(auth.accessToken());
        ResponseEntity<BoardResponse[]> boards = restTemplate.exchange(
                "/api/boards", HttpMethod.GET, new HttpEntity<>(headers), BoardResponse[].class);
        return boards.getBody()[0].id();
    }
}
