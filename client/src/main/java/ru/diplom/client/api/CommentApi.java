package ru.diplom.client.api;

import ru.diplom.client.model.comment.CommentResponse;
import ru.diplom.client.model.comment.CreateCommentRequest;
import ru.diplom.client.model.comment.UpdateCommentRequest;

import java.util.UUID;

public class CommentApi {

    private final ApiClient api;

    public CommentApi(ApiClient api) {
        this.api = api;
    }

    public CommentResponse add(UUID cardId, String text) {
        return api.post("/api/cards/" + cardId + "/comments",
                new CreateCommentRequest(text),
                CommentResponse.class);
    }

    public CommentResponse update(UUID cardId, UUID commentId, String text) {
        return api.patch("/api/cards/" + cardId + "/comments/" + commentId,
                new UpdateCommentRequest(text),
                CommentResponse.class);
    }

    public void delete(UUID cardId, UUID commentId) {
        api.delete("/api/cards/" + cardId + "/comments/" + commentId);
    }
}
