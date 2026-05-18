package ru.diplom.server.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.diplom.server.dto.card.*;
import ru.diplom.server.security.CurrentUser;
import ru.diplom.server.security.UserPrincipal;
import ru.diplom.server.services.CardService;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@Tag(name = "Cards", description = "Card management endpoints")
public class CardController {

    private final CardService cardService;

    @GetMapping("/api/me/cards")
    @Operation(summary = "List cards assigned to the current user across all boards")
    public List<AssignedCardResponse> getMyAssignedCards(@CurrentUser UserPrincipal principal) {
        return cardService.getMyAssignedCards(principal.id());
    }

    @GetMapping("/api/me/tester-cards")
    @Operation(summary = "List cards where current user is tester across all boards")
    public List<AssignedCardResponse> getMyTesterCards(@CurrentUser UserPrincipal principal) {
        return cardService.getMyTesterCards(principal.id());
    }

    @PostMapping("/api/columns/{columnId}/cards")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new card in a column")
    public CardResponse createCard(@PathVariable UUID columnId,
                                   @Valid @RequestBody CreateCardRequest request,
                                   @CurrentUser UserPrincipal principal) {
        return cardService.createCard(columnId, request, principal.id());
    }

    @GetMapping("/api/cards/{id}")
    @Operation(summary = "Get card details with comments")
    public CardDetailResponse getCard(@PathVariable UUID id,
                                      @CurrentUser UserPrincipal principal) {
        return cardService.getCardDetail(id, principal.id());
    }

    @PatchMapping("/api/cards/{id}")
    @Operation(summary = "Update card fields")
    public CardResponse updateCard(@PathVariable UUID id,
                                   @Valid @RequestBody UpdateCardRequest request,
                                   @CurrentUser UserPrincipal principal) {
        return cardService.updateCard(id, request, principal.id());
    }

    @PatchMapping("/api/cards/{id}/move")
    @Operation(summary = "Move card to another column or position")
    public CardResponse moveCard(@PathVariable UUID id,
                                 @Valid @RequestBody MoveCardRequest request,
                                 @CurrentUser UserPrincipal principal) {
        return cardService.moveCard(id, request, principal.id());
    }

    @DeleteMapping("/api/cards/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a card")
    public void deleteCard(@PathVariable UUID id,
                           @CurrentUser UserPrincipal principal) {
        cardService.deleteCard(id, principal.id());
    }

    @PostMapping("/api/cards/{id}/labels/{labelId}")
    @Operation(summary = "Add a label to a card")
    public CardResponse addLabel(@PathVariable UUID id,
                                 @PathVariable UUID labelId,
                                 @CurrentUser UserPrincipal principal) {
        return cardService.addLabel(id, labelId, principal.id());
    }

    @DeleteMapping("/api/cards/{id}/labels/{labelId}")
    @Operation(summary = "Remove a label from a card")
    public CardResponse removeLabel(@PathVariable UUID id,
                                    @PathVariable UUID labelId,
                                    @CurrentUser UserPrincipal principal) {
        return cardService.removeLabel(id, labelId, principal.id());
    }
}
