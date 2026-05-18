package ru.diplom.client.api;

import com.fasterxml.jackson.core.type.TypeReference;
import ru.diplom.client.model.Priority;
import ru.diplom.client.model.card.AssignedCardResponse;
import ru.diplom.client.model.card.CardDetailResponse;
import ru.diplom.client.model.card.CardResponse;
import ru.diplom.client.model.card.CreateCardRequest;
import ru.diplom.client.model.card.MoveCardRequest;
import ru.diplom.client.model.card.UpdateCardRequest;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public class CardApi {

    private final ApiClient api;

    public CardApi(ApiClient api) {
        this.api = api;
    }

    public CardResponse create(UUID columnId, String title, String description,
                               Priority priority, LocalDate dueDate, UUID assigneeId) {
        return api.post("/api/columns/" + columnId + "/cards",
                new CreateCardRequest(title, description, priority, dueDate, assigneeId, null),
                CardResponse.class);
    }

    public CardResponse createInBacklog(UUID columnId, String title) {
        return api.post("/api/columns/" + columnId + "/cards",
                new CreateCardRequest(title, null, null, null, null, true),
                CardResponse.class);
    }

    public List<AssignedCardResponse> getMyAssignedCards() {
        return api.get("/api/me/cards", new TypeReference<List<AssignedCardResponse>>() {});
    }

    public List<AssignedCardResponse> getMyTesterCards() {
        return api.get("/api/me/tester-cards", new TypeReference<List<AssignedCardResponse>>() {});
    }

    public CardDetailResponse getDetail(UUID cardId) {
        return api.get("/api/cards/" + cardId, CardDetailResponse.class);
    }

    public CardResponse update(UUID cardId, UpdateCardRequest request) {
        return api.patch("/api/cards/" + cardId, request, CardResponse.class);
    }

    public CardResponse move(UUID cardId, UUID targetColumnId, double targetPosition) {
        return api.patch("/api/cards/" + cardId + "/move",
                new MoveCardRequest(targetColumnId, targetPosition),
                CardResponse.class);
    }

    public void delete(UUID cardId) {
        api.delete("/api/cards/" + cardId);
    }

    public CardResponse addLabel(UUID cardId, UUID labelId) {
        return api.post("/api/cards/" + cardId + "/labels/" + labelId, null, CardResponse.class);
    }

    public CardResponse removeLabel(UUID cardId, UUID labelId) {
        return api.delete("/api/cards/" + cardId + "/labels/" + labelId, CardResponse.class);
    }
}
