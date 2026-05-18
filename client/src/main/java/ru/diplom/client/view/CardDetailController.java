package ru.diplom.client.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.diplom.client.api.ApiException;
import ru.diplom.client.api.AuthExpiredException;
import ru.diplom.client.model.BoardRole;
import ru.diplom.client.model.board.BoardMemberResponse;
import ru.diplom.client.model.card.CardDetailResponse;
import ru.diplom.client.model.card.UpdateCardRequest;
import ru.diplom.client.model.comment.CommentResponse;
import ru.diplom.client.model.label.LabelResponse;
import ru.diplom.client.session.Services;
import ru.diplom.client.util.Dialogs;
import ru.diplom.client.util.FxAsync;
import ru.diplom.client.util.I18n;

import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Модальное окно деталей карточки: просмотр/редактирование полей,
 * метки, комментарии. Оптимистическая блокировка через поле
 * {@code version} — при 409 перезагружаем и показываем предупреждение.
 *
 * Создаётся и открывается через {@link #open}. FXML не используем —
 * окно динамическое (комментарии, метки, состояние Busy).
 */
public final class CardDetailController {

    private static final Logger log = LoggerFactory.getLogger(CardDetailController.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final Stage stage;
    private final Services services;
    private final UUID boardId;
    private final UUID cardId;
    private final Consumer<Boolean> onClose;

    private CardDetailResponse card;
    private List<LabelResponse> availableLabels = List.of();
    private List<BoardMemberResponse> boardMembers = List.of();
    private boolean changed = false;

    // UI
    private final TextField titleField = new TextField();
    private final TextArea descriptionArea = new TextArea();
    private final ChoiceBox<ru.diplom.client.model.Priority> priorityBox = new ChoiceBox<>();
    private final DatePicker dueDatePicker = new DatePicker();
    private final Label assigneeLabel = new Label();
    private final Button assignButton = new Button(I18n.t("card.assignee.assign"));
    private final FlowPane labelsFlow = new FlowPane(6, 6);
    private final MenuButton addLabelMenu = new MenuButton(I18n.t("card.labels.add"));
    private final VBox commentsBox = new VBox(6);
    private final TextField newCommentField = new TextField();
    private final Button addCommentButton = new Button(I18n.t("card.addComment"));
    private final Button saveButton = new Button(I18n.t("common.save"));
    private final Button deleteButton = new Button(I18n.t("card.delete"));
    private final Button closeButton = new Button(I18n.t("common.close"));
    private final Label statusLabel = new Label();

    public static void open(SceneRouter router, Services services,
                            UUID boardId, UUID cardId, Consumer<Boolean> onClose) {
        new CardDetailController(router, services, boardId, cardId, onClose).show();
    }

    private CardDetailController(SceneRouter router, Services services,
                                 UUID boardId, UUID cardId, Consumer<Boolean> onClose) {
        this.services = services;
        this.boardId = boardId;
        this.cardId = cardId;
        this.onClose = onClose == null ? c -> {} : onClose;

        this.stage = new Stage();
        stage.initOwner(router.stage());
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle(I18n.t("card.title"));
        stage.setOnHidden(e -> this.onClose.accept(changed));

        stage.setScene(new Scene(buildRoot()));
        var css = getClass().getResource("/ru/diplom/client/css/app.css");
        if (css != null) stage.getScene().getStylesheets().add(css.toExternalForm());
    }

    private javafx.scene.Parent buildRoot() {
        // Priority choice
        priorityBox.getItems().add(null);
        priorityBox.getItems().addAll(ru.diplom.client.model.Priority.values());
        priorityBox.setConverter(new StringConverter<>() {
            @Override public String toString(ru.diplom.client.model.Priority p) {
                return p == null ? I18n.t("card.priority.none") : I18n.t("board.priority." + p.name());
            }
            @Override public ru.diplom.client.model.Priority fromString(String s) { return null; }
        });

        titleField.setPromptText(I18n.t("card.title"));
        descriptionArea.setPromptText(I18n.t("card.description"));
        descriptionArea.setPrefRowCount(5);
        descriptionArea.setWrapText(true);

        var grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        var c0 = new ColumnConstraints(); c0.setMinWidth(120);
        var c1 = new ColumnConstraints(); c1.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(c0, c1);

        int r = 0;
        grid.add(new Label(I18n.t("card.title")), 0, r);
        grid.add(titleField, 1, r++);
        grid.add(new Label(I18n.t("card.description")), 0, r);
        grid.add(descriptionArea, 1, r++);
        grid.add(new Label(I18n.t("card.priority")), 0, r);
        grid.add(priorityBox, 1, r++);
        grid.add(new Label(I18n.t("card.dueDate")), 0, r);
        grid.add(dueDatePicker, 1, r++);
        assignButton.setOnAction(e -> onAssignee());
        var assigneeRow = new HBox(8, assigneeLabel, assignButton);
        assigneeRow.setAlignment(Pos.CENTER_LEFT);
        grid.add(new Label(I18n.t("card.assignee")), 0, r);
        grid.add(assigneeRow, 1, r++);

        var labelsHeader = new HBox(8, new Label(I18n.t("card.labels")), addLabelMenu);
        labelsHeader.setAlignment(Pos.CENTER_LEFT);
        grid.add(labelsHeader, 0, r, 2, 1);
        r++;
        grid.add(labelsFlow, 0, r, 2, 1);

        var commentsHeader = new Label(I18n.t("card.comments"));
        commentsHeader.getStyleClass().add("section-title");

        var newCommentRow = new HBox(6, newCommentField, addCommentButton);
        newCommentField.setPromptText(I18n.t("card.addComment.placeholder"));
        HBox.setHgrow(newCommentField, Priority.ALWAYS);
        addCommentButton.setOnAction(e -> onAddComment());

        var commentsScroll = new ScrollPane(commentsBox);
        commentsScroll.setFitToWidth(true);
        commentsScroll.setPrefViewportHeight(160);

        var spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        var buttons = new HBox(8, deleteButton, spacer, statusLabel, saveButton, closeButton);
        buttons.setAlignment(Pos.CENTER_LEFT);
        statusLabel.getStyleClass().add("hint");
        deleteButton.getStyleClass().add("danger-button");
        saveButton.getStyleClass().add("primary-button");
        saveButton.setOnAction(e -> onSave());
        deleteButton.setOnAction(e -> onDelete());
        closeButton.setOnAction(e -> stage.close());

        var root = new VBox(12,
                grid,
                new Separator(),
                commentsHeader,
                newCommentRow,
                commentsScroll,
                new Separator(),
                buttons);
        root.setPadding(new Insets(16));
        root.setPrefWidth(640);
        root.getStyleClass().add("card-detail-root");
        return root;
    }

    private void show() {
        setBusy(true, I18n.t("common.loading"));
        FxAsync.run(this::fetchAll, this::applyState, err -> {
            handleError("card.loadError", err);
            stage.close();
        });
        stage.show();
    }

    private record FetchedState(CardDetailResponse card, List<LabelResponse> labels,
                                List<BoardMemberResponse> members) {}

    private FetchedState fetchAll() {
        var c = services.cardApi().getDetail(cardId);
        List<LabelResponse> labels;
        try {
            labels = services.labelApi().getLabels(boardId);
        } catch (RuntimeException e) {
            log.debug("Не удалось загрузить метки доски: {}", e.getMessage());
            labels = List.of();
        }
        List<BoardMemberResponse> members;
        try {
            var detail = services.boardApi().getDetail(boardId);
            members = detail.members() == null ? List.of() : detail.members();
        } catch (RuntimeException e) {
            log.debug("Не удалось загрузить участников доски: {}", e.getMessage());
            members = List.of();
        }
        return new FetchedState(c, labels, members);
    }

    private void applyState(FetchedState state) {
        this.card = state.card();
        this.availableLabels = state.labels() == null ? List.of() : state.labels();
        this.boardMembers = state.members() == null ? List.of() : state.members();
        assignButton.setText(canPickAssignee()
                ? I18n.t("card.assignee.assign")
                : I18n.t("card.assignee.become"));
        titleField.setText(card.title() == null ? "" : card.title());
        descriptionArea.setText(card.description() == null ? "" : card.description());
        priorityBox.setValue(card.priority());
        dueDatePicker.setValue(card.dueDate());
        if (card.assignee() != null) {
            var a = card.assignee();
            assigneeLabel.setText(a.displayName() != null ? a.displayName() : a.username());
        } else {
            assigneeLabel.setText(I18n.t("board.noAssignee"));
        }
        boolean canEdit = canEditCard();
        saveButton.setVisible(canEdit);
        saveButton.setManaged(canEdit);
        deleteButton.setVisible(canEdit);
        deleteButton.setManaged(canEdit);
        titleField.setEditable(canEdit);
        descriptionArea.setEditable(canEdit);
        priorityBox.setDisable(!canEdit);
        dueDatePicker.setDisable(!canEdit);

        renderLabels();
        renderComments();
        setBusy(false, "");
    }

    private boolean canEditCard() {
        if (services.session().isAdmin()) return true;
        var me = services.session().user();
        if (me == null) return false;
        return boardMembers.stream()
                .filter(m -> m.user() != null && Objects.equals(m.user().id(), me.id()))
                .map(BoardMemberResponse::role)
                .anyMatch(r -> r == BoardRole.OWNER || r == BoardRole.EDITOR);
    }

    private void renderLabels() {
        labelsFlow.getChildren().clear();
        var attached = card.labels() == null ? List.<LabelResponse>of() : card.labels();
        for (var l : attached) {
            labelsFlow.getChildren().add(labelChip(l));
        }
        // меню добавления: список availableLabels минус уже прикреплённые
        addLabelMenu.getItems().clear();
        for (var l : availableLabels) {
            boolean already = attached.stream().anyMatch(x -> Objects.equals(x.id(), l.id()));
            if (already) continue;
            var mi = new MenuItem(l.name());
            mi.setOnAction(e -> onAddLabel(l.id()));
            addLabelMenu.getItems().add(mi);
        }
        if (addLabelMenu.getItems().isEmpty()) {
            var mi = new MenuItem(I18n.t("card.labels.none"));
            mi.setDisable(true);
            addLabelMenu.getItems().add(mi);
        }
    }

    private javafx.scene.Node labelChip(LabelResponse l) {
        var name = new Label(l.name());
        name.getStyleClass().add("label-chip");
        if (l.color() != null && !l.color().isBlank()) {
            name.setStyle("-fx-background-color:" + l.color() + "; -fx-text-fill: white;");
        }
        var removeBtn = new Button("×");
        removeBtn.getStyleClass().add("label-chip-remove");
        removeBtn.setOnAction(e -> onRemoveLabel(l.id()));
        var row = new HBox(2, name, removeBtn);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void renderComments() {
        commentsBox.getChildren().clear();
        var comments = card.comments() == null ? List.<CommentResponse>of() : card.comments();
        if (comments.isEmpty()) {
            var empty = new Label(I18n.t("board.cards.empty"));
            empty.getStyleClass().add("hint");
            commentsBox.getChildren().add(empty);
            return;
        }
        var me = services.session().user();
        UUID myId = me == null ? null : me.id();
        var sorted = new java.util.ArrayList<>(comments);
        sorted.sort(java.util.Comparator.comparing(c -> c.createdAt() == null
                ? java.time.Instant.EPOCH : c.createdAt()));
        for (var c : sorted) {
            var authorName = c.author() != null
                    ? Optional.ofNullable(c.author().displayName()).orElse(c.author().username())
                    : "?";
            var header = new Label(authorName + "  ·  "
                    + (c.createdAt() == null ? "" : DATE_FMT.format(c.createdAt().atZone(java.time.ZoneId.systemDefault())))
                    + (c.editedAt() != null ? "  (изм.)" : ""));
            header.getStyleClass().add("hint");
            var text = new Label(c.text() == null ? "" : c.text());
            text.setWrapText(true);

            var row = new VBox(2, header, text);
            row.getStyleClass().add("comment-row");

            boolean mine = myId != null && c.author() != null && Objects.equals(myId, c.author().id());
            if (mine) {
                var editBtn = new Button(I18n.t("card.comment.edit"));
                editBtn.setOnAction(e -> onEditComment(c));
                var delBtn = new Button(I18n.t("card.comment.delete"));
                delBtn.setOnAction(e -> onDeleteComment(c));
                var actions = new HBox(6, editBtn, delBtn);
                row.getChildren().add(actions);
            }
            commentsBox.getChildren().add(row);
        }
    }

    // ---------- Actions ----------

    private void onSave() {
        if (card == null) return;
        var title = titleField.getText() == null ? "" : titleField.getText().trim();
        if (title.isEmpty()) {
            Dialogs.error(I18n.t("common.error"), I18n.t("card.title.required"));
            return;
        }
        var descRaw = descriptionArea.getText();
        var description = descRaw == null ? null : (descRaw.isBlank() ? null : descRaw);
        var priority = priorityBox.getValue();
        var due = dueDatePicker.getValue();
        UUID assigneeId = card.assignee() == null ? null : card.assignee().id();
        var req = new UpdateCardRequest(title, description, priority, due, assigneeId, null, card.version(), null, null);

        setBusy(true, I18n.t("common.loading"));
        FxAsync.run(
                () -> services.cardApi().update(cardId, req),
                updated -> {
                    changed = true;
                    reloadAfterChange();
                },
                err -> {
                    if (err instanceof ApiException api && api.isConflict()) {
                        Dialogs.warning(I18n.t("common.warning"), I18n.t("card.version.conflict"));
                        reloadAfterChange();
                    } else {
                        handleError("card.saveError", err);
                    }
                });
    }

    private void onDelete() {
        if (card == null) return;
        var confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle(I18n.t("card.delete"));
        confirm.setHeaderText(I18n.t("card.delete.header"));
        confirm.setContentText(I18n.t("card.delete.content", card.title() == null ? "" : card.title()));
        confirm.getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
        Dialogs.applyStyle(confirm);
        var chosen = confirm.showAndWait();
        if (chosen.isEmpty() || chosen.get() != ButtonType.OK) return;

        setBusy(true, I18n.t("common.loading"));
        FxAsync.run(
                () -> { services.cardApi().delete(cardId); return null; },
                v -> {
                    changed = true;
                    stage.close();
                },
                err -> handleError("card.deleteError", err));
    }

    private void onAddLabel(UUID labelId) {
        setBusy(true, I18n.t("common.loading"));
        FxAsync.run(
                () -> services.cardApi().addLabel(cardId, labelId),
                updated -> { changed = true; reloadAfterChange(); },
                err -> handleError("card.labelError", err));
    }

    private void onRemoveLabel(UUID labelId) {
        setBusy(true, I18n.t("common.loading"));
        FxAsync.run(
                () -> services.cardApi().removeLabel(cardId, labelId),
                updated -> { changed = true; reloadAfterChange(); },
                err -> handleError("card.labelError", err));
    }

    private void onAddComment() {
        var text = newCommentField.getText();
        if (text == null || text.isBlank()) return;
        setBusy(true, I18n.t("common.loading"));
        FxAsync.run(
                () -> services.commentApi().add(cardId, text.trim()),
                added -> {
                    newCommentField.clear();
                    changed = true;
                    reloadAfterChange();
                },
                err -> handleError("card.comment.saveError", err));
    }

    private void onEditComment(CommentResponse c) {
        var dialog = new TextInputDialog(c.text() == null ? "" : c.text());
        dialog.setTitle(I18n.t("card.comment.edit"));
        dialog.setHeaderText(null);
        dialog.setContentText(I18n.t("card.comments"));
        Dialogs.applyStyle(dialog);
        var res = dialog.showAndWait();
        if (res.isEmpty()) return;
        var newText = res.get().trim();
        if (newText.isEmpty()) return;

        setBusy(true, I18n.t("common.loading"));
        FxAsync.run(
                () -> services.commentApi().update(cardId, c.id(), newText),
                updated -> { changed = true; reloadAfterChange(); },
                err -> handleError("card.comment.saveError", err));
    }

    private void onDeleteComment(CommentResponse c) {
        var confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle(I18n.t("card.comment.delete"));
        confirm.setHeaderText(I18n.t("card.comment.deleteConfirm"));
        confirm.getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
        Dialogs.applyStyle(confirm);
        var chosen = confirm.showAndWait();
        if (chosen.isEmpty() || chosen.get() != ButtonType.OK) return;

        setBusy(true, I18n.t("common.loading"));
        FxAsync.run(
                () -> { services.commentApi().delete(cardId, c.id()); return null; },
                v -> { changed = true; reloadAfterChange(); },
                err -> handleError("card.comment.deleteError", err));
    }

    private void onAssignee() {
        if (canPickAssignee()) {
            pickMemberDialog().ifPresent(this::applyAssignee);
        } else {
            var me = services.session().user();
            if (me != null) applyAssignee(me.id());
        }
    }

    /** true — admin системы или OWNER/EDITOR на этой доске. */
    private boolean canPickAssignee() {
        if (services.session().isAdmin()) return true;
        var me = services.session().user();
        if (me == null) return false;
        return boardMembers.stream()
                .filter(m -> m.user() != null && Objects.equals(m.user().id(), me.id()))
                .map(BoardMemberResponse::role)
                .anyMatch(r -> r == BoardRole.OWNER || r == BoardRole.EDITOR);
    }

    /** Модальный диалог выбора участника. Возвращает UUID выбранного пользователя. */
    private Optional<UUID> pickMemberDialog() {
        var dialog = new Stage();
        dialog.initOwner(stage);
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setTitle(I18n.t("card.assignee.pick.title"));

        var list = new ListView<BoardMemberResponse>();
        list.getItems().setAll(boardMembers);
        list.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(BoardMemberResponse item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.user() == null) { setText(null); return; }
                var u = item.user();
                var name = u.displayName() != null ? u.displayName() : u.username();
                setText(name + "  ·  " + localizeRole(item.role()));
            }
        });
        list.setPrefHeight(220);

        var okBtn = new Button(I18n.t("common.ok"));
        okBtn.getStyleClass().add("primary-button");
        okBtn.setDisable(true);
        var cancelBtn = new Button(I18n.t("common.cancel"));
        list.getSelectionModel().selectedItemProperty().addListener(
                (obs, old, sel) -> okBtn.setDisable(sel == null));

        if (boardMembers.isEmpty()) {
            var empty = new Label(I18n.t("card.assignee.noMembers"));
            empty.getStyleClass().add("hint");
            list.setPlaceholder(empty);
        }

        var result = new UUID[1];
        okBtn.setOnAction(e -> {
            var sel = list.getSelectionModel().getSelectedItem();
            if (sel != null && sel.user() != null) result[0] = sel.user().id();
            dialog.close();
        });
        cancelBtn.setOnAction(e -> dialog.close());

        var buttons = new HBox(8, okBtn, cancelBtn);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        var root = new VBox(10, list, buttons);
        root.setPadding(new Insets(12));
        root.setPrefWidth(340);

        var scene = new Scene(root);
        var css = getClass().getResource("/ru/diplom/client/css/app.css");
        if (css != null) scene.getStylesheets().add(css.toExternalForm());
        dialog.setScene(scene);
        dialog.showAndWait();
        return Optional.ofNullable(result[0]);
    }

    private String localizeRole(BoardRole role) {
        if (role == null) return "";
        return I18n.t("members.role." + role.name());
    }

    /** Отправляет PATCH с новым assigneeId, не трогая остальные поля. */
    private void applyAssignee(UUID assigneeId) {
        if (card == null) return;
        var title = titleField.getText() == null || titleField.getText().isBlank()
                ? (card.title() == null ? "" : card.title())
                : titleField.getText().trim();
        var req = new UpdateCardRequest(title, card.description(),
                card.priority(), card.dueDate(), assigneeId, null, card.version(), null, null);
        setBusy(true, I18n.t("common.loading"));
        FxAsync.run(
                () -> services.cardApi().update(cardId, req),
                updated -> { changed = true; reloadAfterChange(); },
                err -> {
                    if (err instanceof ApiException api && api.isConflict()) {
                        Dialogs.warning(I18n.t("common.warning"), I18n.t("card.version.conflict"));
                        reloadAfterChange();
                    } else {
                        handleError("card.assignee.assignError", err);
                    }
                });
    }

    private void reloadAfterChange() {
        setBusy(true, I18n.t("common.loading"));
        FxAsync.run(
                () -> services.cardApi().getDetail(cardId),
                newCard -> {
                    this.card = newCard;
                    applyState(new FetchedState(newCard, availableLabels, boardMembers));
                },
                err -> handleError("card.loadError", err));
    }

    // ---------- Helpers ----------

    private void handleError(String key, Throwable err) {
        setBusy(false, "");
        if (err instanceof AuthExpiredException) {
            services.session().clear();
            // Закрываем окно; LoginController покажется через основной роутер,
            // когда родительский экран поймает AuthExpiredException.
            stage.close();
            return;
        }
        String msg;
        if (err instanceof ApiException api && api.problem() != null && api.problem().detail() != null) {
            msg = api.problem().detail();
        } else {
            msg = err.getMessage() == null ? err.getClass().getSimpleName() : err.getMessage();
        }
        Dialogs.error(I18n.t("common.error"), I18n.t(key, msg));
    }

    private void setBusy(boolean busy, String message) {
        saveButton.setDisable(busy);
        deleteButton.setDisable(busy);
        addCommentButton.setDisable(busy);
        addLabelMenu.setDisable(busy);
        assignButton.setDisable(busy);
        statusLabel.setText(message == null ? "" : message);
    }
}
