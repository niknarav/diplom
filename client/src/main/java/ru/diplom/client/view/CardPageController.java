package ru.diplom.client.view;

import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.diplom.client.api.ApiException;
import ru.diplom.client.api.AuthExpiredException;
import ru.diplom.client.model.BoardRole;
import ru.diplom.client.model.board.BoardDetailResponse;
import ru.diplom.client.model.board.BoardMemberResponse;
import ru.diplom.client.model.card.CardDetailResponse;
import ru.diplom.client.model.card.UpdateCardRequest;
import ru.diplom.client.model.column.ColumnResponse;
import ru.diplom.client.model.comment.CommentResponse;
import ru.diplom.client.model.label.LabelResponse;
import ru.diplom.client.session.Services;
import ru.diplom.client.util.Dialogs;
import ru.diplom.client.util.FxAsync;
import ru.diplom.client.util.I18n;

import java.time.format.DateTimeFormatter;
import java.util.*;

public class CardPageController {

    private static final Logger log = LoggerFactory.getLogger(CardPageController.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private SceneRouter router;
    private Services services;
    private UUID cardId;
    private UUID boardId;
    private Runnable onBack;

    private CardDetailResponse card;
    private List<LabelResponse> availableLabels = List.of();
    private List<BoardMemberResponse> boardMembers = List.of();
    private List<ColumnResponse> boardColumns = List.of();
    private boolean changed = false;

    // ── UI fields ──────────────────────────────────────────────
    @FXML private VBox sidebarPlaceholder;
    @FXML private Label titleBarLabel;
    @FXML private Label statusLabel;
    @FXML private Button saveButton;
    @FXML private Button deleteButton;
    @FXML private Button backButton;
    @FXML private VBox contentBox;

    // editable controls (built programmatically into contentBox)
    private TextField titleField;
    private TextArea descriptionArea;
    private ChoiceBox<ru.diplom.client.model.Priority> priorityBox;
    private DatePicker dueDatePicker;
    private Label assigneeLabel;
    private Button assignButton;
    private Label testerLabel;
    private Button testerButton;
    private Hyperlink sprintLink;
    private ComboBox<ColumnResponse> statusCombo;
    private Button statusSaveButton;
    private FlowPane labelsFlow;
    private MenuButton addLabelMenu;
    private VBox commentsBox;
    private TextField newCommentField;
    private Spinner<Integer> storyPointsSpinner;

    public CardPageController(SceneRouter router, Services services) {
        this.router = router;
        this.services = services;
    }

    /** Вызывается из SceneRouter после загрузки FXML. */
    public void init(UUID cardId, UUID boardId, Runnable onBack) {
        this.cardId = cardId;
        this.boardId = boardId;
        this.onBack  = onBack != null ? onBack : router::showSprintBoard;
    }

    @FXML
    public void initialize() {
        var sidebar = Sidebar.build(router, services, Sidebar.Page.SPRINTS);
        sidebarPlaceholder.getChildren().setAll(sidebar);
        VBox.setVgrow(sidebar, Priority.ALWAYS);
        buildContent();
    }

    public void loadCard() {
        setBusy(true);
        FxAsync.run(this::fetchAll, this::applyState,
                err -> handleError("card.loadError", err));
    }

    // ── Build UI ────────────────────────────────────────────────

    private void buildContent() {
        titleField        = new TextField();
        descriptionArea   = new TextArea();
        priorityBox       = new ChoiceBox<>();
        dueDatePicker     = new DatePicker();
        assigneeLabel     = new Label();
        assigneeLabel.getStyleClass().add("card-page-value");
        assignButton      = new Button(I18n.t("card.assignee.assign"));
        testerLabel       = new Label();
        testerLabel.getStyleClass().add("card-page-value");
        testerButton      = new Button(I18n.t("card.tester.assign"));
        sprintLink        = new Hyperlink();
        statusCombo       = new ComboBox<>();
        statusSaveButton  = new Button(I18n.t("card.status.change"));
        labelsFlow        = new FlowPane(6, 6);
        addLabelMenu      = new MenuButton(I18n.t("card.labels.add"));
        commentsBox       = new VBox(6);
        newCommentField   = new TextField();
        storyPointsSpinner = new Spinner<>(0, 200, 0);
        storyPointsSpinner.setEditable(true);
        storyPointsSpinner.setPrefWidth(90);

        priorityBox.getItems().add(null);
        priorityBox.getItems().addAll(ru.diplom.client.model.Priority.values());
        priorityBox.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(ru.diplom.client.model.Priority p) {
                return p == null ? I18n.t("card.priority.none") : I18n.t("board.priority." + p.name());
            }
            @Override public ru.diplom.client.model.Priority fromString(String s) { return null; }
        });

        statusCombo.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(ColumnResponse c) { return c == null ? "" : c.name(); }
            @Override public ColumnResponse fromString(String s) { return null; }
        });
        statusCombo.setPrefWidth(220);
        statusSaveButton.getStyleClass().add("topbar-btn");
        statusSaveButton.setOnAction(e -> onStatusChange());

        titleField.setPromptText(I18n.t("card.title"));
        descriptionArea.setPromptText(I18n.t("card.description"));
        descriptionArea.setPrefRowCount(6);
        descriptionArea.setWrapText(true);

        assignButton.setOnAction(e -> onAssignee());
        testerButton.setOnAction(e -> onTester());

        var grid = new GridPane();
        grid.setHgap(14); grid.setVgap(12);
        var c0 = new ColumnConstraints(); c0.setMinWidth(130); c0.setPrefWidth(140);
        var c1 = new ColumnConstraints(); c1.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(c0, c1);

        int r = 0;
        grid.add(fieldLabel(I18n.t("card.title")),       0, r); grid.add(titleField,      1, r++);
        grid.add(fieldLabel(I18n.t("card.description")), 0, r); grid.add(descriptionArea, 1, r++);
        grid.add(fieldLabel(I18n.t("card.priority")),    0, r); grid.add(priorityBox,     1, r++);
        grid.add(fieldLabel(I18n.t("card.dueDate")),     0, r); grid.add(dueDatePicker,   1, r++);
        grid.add(fieldLabel(I18n.t("card.storyPoints")), 0, r); grid.add(storyPointsSpinner, 1, r++);

        var assignRow = new HBox(8, assigneeLabel, assignButton);
        assignRow.setAlignment(Pos.CENTER_LEFT);
        grid.add(fieldLabel(I18n.t("card.assignee")), 0, r); grid.add(assignRow, 1, r++);

        var testerRow = new HBox(8, testerLabel, testerButton);
        testerRow.setAlignment(Pos.CENTER_LEFT);
        grid.add(fieldLabel(I18n.t("card.tester")), 0, r); grid.add(testerRow, 1, r++);

        grid.add(fieldLabel(I18n.t("card.sprint")), 0, r); grid.add(sprintLink, 1, r++);

        var statusRow = new HBox(8, statusCombo, statusSaveButton);
        statusRow.setAlignment(Pos.CENTER_LEFT);
        grid.add(fieldLabel(I18n.t("card.status")), 0, r); grid.add(statusRow, 1, r++);

        var labelsHeader = new HBox(8, fieldLabel(I18n.t("card.labels")), addLabelMenu);
        labelsHeader.setAlignment(Pos.CENTER_LEFT);
        grid.add(labelsHeader, 0, r, 2, 1); r++;
        grid.add(labelsFlow,   0, r, 2, 1); r++;

        var sep1 = new Separator(); VBox.setMargin(sep1, new Insets(12, 0, 12, 0));

        var commentsHeader = new Label(I18n.t("card.comments"));
        commentsHeader.getStyleClass().add("card-page-section-title");

        newCommentField.setPromptText(I18n.t("card.addComment.placeholder"));
        HBox.setHgrow(newCommentField, Priority.ALWAYS);
        var addCommentBtn = new Button(I18n.t("card.addComment"));
        addCommentBtn.getStyleClass().add("topbar-btn");
        addCommentBtn.setOnAction(e -> onAddComment());
        var commentInputRow = new HBox(8, newCommentField, addCommentBtn);
        commentInputRow.setAlignment(Pos.CENTER_LEFT);

        contentBox.getChildren().addAll(grid, sep1, commentsHeader, commentInputRow, commentsBox);
    }

    private Label fieldLabel(String text) {
        var lbl = new Label(text);
        lbl.getStyleClass().add("card-page-field-label");
        return lbl;
    }

    // ── Data ────────────────────────────────────────────────────

    private record FetchedState(CardDetailResponse card, List<LabelResponse> labels,
                                List<BoardMemberResponse> members, List<ColumnResponse> columns) {}

    private FetchedState fetchAll() {
        var c = services.cardApi().getDetail(cardId);
        List<LabelResponse> labels;
        try { labels = services.labelApi().getLabels(boardId); }
        catch (RuntimeException e) { log.debug("labels: {}", e.getMessage()); labels = List.of(); }
        List<BoardMemberResponse> members;
        List<ColumnResponse> columns = List.of();
        try {
            BoardDetailResponse detail = services.boardApi().getDetail(boardId);
            members = detail.members() != null ? detail.members() : List.of();
            columns = detail.columns() != null
                    ? detail.columns().stream()
                        .sorted(java.util.Comparator.comparingDouble(ColumnResponse::position))
                        .toList()
                    : List.of();
        } catch (RuntimeException e) { log.debug("board detail: {}", e.getMessage()); members = List.of(); }
        return new FetchedState(c, labels, members, columns);
    }

    private void applyState(FetchedState state) {
        this.card = state.card();
        this.availableLabels = state.labels() != null ? state.labels() : List.of();
        this.boardMembers    = state.members() != null ? state.members() : List.of();
        this.boardColumns    = state.columns() != null ? state.columns() : List.of();

        titleBarLabel.setText(card.title() != null ? card.title() : "");
        titleField.setText(card.title() != null ? card.title() : "");
        descriptionArea.setText(card.description() != null ? card.description() : "");
        priorityBox.setValue(card.priority());
        dueDatePicker.setValue(card.dueDate());

        int sp = card.storyPoints() != null ? card.storyPoints() : 0;
        storyPointsSpinner.getValueFactory().setValue(sp);

        // Assignee
        assignButton.setText(canPickAssignee()
                ? I18n.t("card.assignee.assign") : I18n.t("card.assignee.become"));
        assigneeLabel.setText(card.assignee() != null
                ? Optional.ofNullable(card.assignee().displayName()).orElse(card.assignee().username())
                : I18n.t("board.noAssignee"));

        // Tester
        testerLabel.setText(card.tester() != null
                ? Optional.ofNullable(card.tester().displayName()).orElse(card.tester().username())
                : I18n.t("board.noAssignee"));

        // Sprint
        if (card.sprintId() != null && card.sprintName() != null) {
            sprintLink.setText(card.sprintName());
            sprintLink.setDisable(false);
            sprintLink.setOnAction(e -> router.showSprintKanban(card.sprintId()));
        } else {
            sprintLink.setText(I18n.t("backlog.title"));
            sprintLink.setDisable(true);
            sprintLink.setOnAction(null);
        }

        // Status dropdown
        statusCombo.getItems().setAll(boardColumns);
        ColumnResponse current = boardColumns.stream()
                .filter(col -> col.id() != null && col.id().equals(card.columnId()))
                .findFirst().orElse(null);
        statusCombo.setValue(current);

        boolean canChangeStatus = canChangeStatus();
        statusCombo.setDisable(!canChangeStatus);
        statusSaveButton.setDisable(!canChangeStatus);
        if (!canChangeStatus) {
            statusSaveButton.setTooltip(new Tooltip(I18n.t("card.status.noPermission")));
        } else {
            statusSaveButton.setTooltip(null);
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
        setBusy(false);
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

    /** Может ли текущий пользователь менять статус (колонку) задачи. */
    private boolean canChangeStatus() {
        if (services.session().isAdmin()) return true;
        var me = services.session().user();
        if (me == null) return false;
        // Назначенный тестировщик
        if (card.tester() != null && Objects.equals(card.tester().id(), me.id())) return true;

        if (card.assignee() != null && Objects.equals(card.assignee().id(), me.id())) return true;

        // Владелец доски
        return boardMembers.stream()
                .filter(m -> m.user() != null && Objects.equals(m.user().id(), me.id()))
                .map(BoardMemberResponse::role)
                .anyMatch(r -> r == BoardRole.OWNER);
    }

    private void renderLabels() {
        labelsFlow.getChildren().clear();
        var attached = card.labels() != null ? card.labels() : List.<LabelResponse>of();
        attached.forEach(l -> labelsFlow.getChildren().add(labelChip(l)));

        addLabelMenu.getItems().clear();
        availableLabels.stream()
                .filter(l -> attached.stream().noneMatch(a -> Objects.equals(a.id(), l.id())))
                .forEach(l -> {
                    var mi = new MenuItem(l.name());
                    mi.setOnAction(e -> onAddLabel(l.id()));
                    addLabelMenu.getItems().add(mi);
                });
        if (addLabelMenu.getItems().isEmpty()) {
            var mi = new MenuItem(I18n.t("card.labels.none"));
            mi.setDisable(true);
            addLabelMenu.getItems().add(mi);
        }
    }

    private Node labelChip(LabelResponse l) {
        var name = new Label(l.name());
        name.getStyleClass().add("label-chip");
        if (l.color() != null && !l.color().isBlank())
            name.setStyle("-fx-background-color:" + l.color() + ";-fx-text-fill:white;");
        var rm = new Button("×");
        rm.getStyleClass().add("label-chip-remove");
        rm.setOnAction(e -> onRemoveLabel(l.id()));
        var row = new HBox(2, name, rm);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void renderComments() {
        commentsBox.getChildren().clear();
        var comments = card.comments() != null ? card.comments() : List.<CommentResponse>of();
        if (comments.isEmpty()) {
            var hint = new Label(I18n.t("board.cards.empty"));
            hint.getStyleClass().add("hint");
            commentsBox.getChildren().add(hint);
            return;
        }
        var me = services.session().user();
        UUID myId = me != null ? me.id() : null;
        var sorted = new ArrayList<>(comments);
        sorted.sort(Comparator.comparing(c -> c.createdAt() != null ? c.createdAt() : java.time.Instant.EPOCH));
        for (var c : sorted) {
            String author = c.author() != null
                    ? Optional.ofNullable(c.author().displayName()).orElse(c.author().username()) : "?";
            String when = c.createdAt() != null
                    ? DATE_FMT.format(c.createdAt().atZone(java.time.ZoneId.systemDefault())) : "";
            var header = new Label(author + "  ·  " + when + (c.editedAt() != null ? "  (изм.)" : ""));
            header.getStyleClass().add("hint");
            var text = new Label(c.text() != null ? c.text() : "");
            text.setWrapText(true);
            var row = new VBox(2, header, text);
            row.getStyleClass().add("comment-row");
            boolean mine = myId != null && c.author() != null && Objects.equals(myId, c.author().id());
            if (mine) {
                var editBtn = new Button(I18n.t("card.comment.edit"));
                editBtn.setOnAction(e -> onEditComment(c));
                var delBtn = new Button(I18n.t("card.comment.delete"));
                delBtn.setOnAction(e -> onDeleteComment(c));
                row.getChildren().add(new HBox(6, editBtn, delBtn));
            }
            commentsBox.getChildren().add(row);
        }
    }

    // ── Actions ─────────────────────────────────────────────────

    @FXML
    private void onBack() {
        onBack.run();
    }

    @FXML
    private void onSave() {
        if (card == null) return;
        String title = titleField.getText() == null ? "" : titleField.getText().trim();
        if (title.isEmpty()) { Dialogs.error(I18n.t("common.error"), I18n.t("card.title.required")); return; }
        String desc = descriptionArea.getText();
        Integer sp = storyPointsSpinner.getValue();
        var req = new UpdateCardRequest(
                title,
                desc == null || desc.isBlank() ? null : desc,
                priorityBox.getValue(),
                dueDatePicker.getValue(),
                card.assignee() != null ? card.assignee().id() : null,
                card.tester() != null ? card.tester().id() : null,
                card.version(),
                sp > 0 ? sp : null,
                null
        );
        setBusy(true);
        FxAsync.run(
                () -> services.cardApi().update(cardId, req),
                updated -> {
                    changed = true;
                    reloadCard();
                    Dialogs.info(I18n.t("common.info"), I18n.t("card.saved"));
                },
                err -> {
                    if (err instanceof ApiException api && api.isConflict()) {
                        Dialogs.warning(I18n.t("common.warning"), I18n.t("card.version.conflict"));
                        reloadCard();
                    } else handleError("card.saveError", err);
                });
    }

    private void onStatusChange() {
        if (card == null) return;
        ColumnResponse target = statusCombo.getValue();
        if (target == null || Objects.equals(target.id(), card.columnId())) return;

        double pos = 1024.0;
        if (target.cards() != null && !target.cards().isEmpty()) {
            pos = target.cards().stream()
                    .mapToDouble(c -> c.position())
                    .max().orElse(0) + 1024.0;
        }
        final double finalPos = pos;
        setBusy(true);
        FxAsync.run(
                () -> services.cardApi().move(cardId, target.id(), finalPos),
                v -> { changed = true; reloadCard(); },
                err -> {
                    if (err instanceof ApiException api && api.isForbidden()) {
                        setBusy(false);
                        Dialogs.warning(I18n.t("common.warning"), I18n.t("card.status.noPermission"));
                        reloadCard();
                    } else handleError("card.saveError", err);
                });
    }

    @FXML
    private void onDelete() {
        if (card == null) return;
        var confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle(I18n.t("card.delete"));
        confirm.setHeaderText(I18n.t("card.delete.header"));
        confirm.setContentText(I18n.t("card.delete.content", card.title() != null ? card.title() : ""));
        confirm.getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
        Dialogs.applyStyle(confirm);
        confirm.showAndWait().ifPresent(bt -> {
            if (bt != ButtonType.OK) return;
            setBusy(true);
            FxAsync.run(
                    () -> { services.cardApi().delete(cardId); return null; },
                    v -> {
                        Dialogs.info(I18n.t("common.info"), I18n.t("card.deleted"));
                        onBack.run();
                    },
                    err -> handleError("card.deleteError", err));
        });
    }

    private void onAddLabel(UUID labelId) {
        setBusy(true);
        FxAsync.run(() -> services.cardApi().addLabel(cardId, labelId),
                v -> { changed = true; reloadCard(); },
                err -> handleError("card.labelError", err));
    }

    private void onRemoveLabel(UUID labelId) {
        setBusy(true);
        FxAsync.run(() -> services.cardApi().removeLabel(cardId, labelId),
                v -> { changed = true; reloadCard(); },
                err -> handleError("card.labelError", err));
    }

    private void onAddComment() {
        String text = newCommentField.getText();
        if (text == null || text.isBlank()) return;
        setBusy(true);
        FxAsync.run(
                () -> services.commentApi().add(cardId, text.trim()),
                v -> { newCommentField.clear(); changed = true; reloadCard(); },
                err -> handleError("card.comment.saveError", err));
    }

    private void onEditComment(CommentResponse c) {
        var dialog = new TextInputDialog(c.text() != null ? c.text() : "");
        dialog.setTitle(I18n.t("card.comment.edit"));
        dialog.setHeaderText(null);
        Dialogs.applyStyle(dialog);
        dialog.showAndWait().ifPresent(newText -> {
            if (newText.isBlank()) return;
            setBusy(true);
            FxAsync.run(() -> services.commentApi().update(cardId, c.id(), newText.trim()),
                    v -> { changed = true; reloadCard(); },
                    err -> handleError("card.comment.saveError", err));
        });
    }

    private void onDeleteComment(CommentResponse c) {
        var confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle(I18n.t("card.comment.delete"));
        confirm.setHeaderText(I18n.t("card.comment.deleteConfirm"));
        confirm.getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
        Dialogs.applyStyle(confirm);
        confirm.showAndWait().ifPresent(bt -> {
            if (bt != ButtonType.OK) return;
            setBusy(true);
            FxAsync.run(() -> { services.commentApi().delete(cardId, c.id()); return null; },
                    v -> { changed = true; reloadCard(); },
                    err -> handleError("card.comment.deleteError", err));
        });
    }

    private void onAssignee() {
        if (canPickAssignee()) {
            var developers = boardMembers.stream()
                    .filter(m -> m.role() == BoardRole.DEVELOPER)
                    .toList();
            pickMember(I18n.t("card.assignee.pick.title"), developers).ifPresent(this::applyAssignee);
        } else {
            var me = services.session().user();
            if (me != null) applyAssignee(me.id());
        }
    }

    private void onTester() {
        if (canPickAssignee()) {
            var testers = boardMembers.stream()
                    .filter(m -> m.role() == BoardRole.TESTER)
                    .toList();
            pickMember(I18n.t("card.tester.pick.title"), testers).ifPresent(this::applyTester);
        } else {
            var me = services.session().user();
            if (me != null) applyTester(me.id());
        }
    }

    private boolean canPickAssignee() {
        if (services.session().isAdmin()) return true;
        var me = services.session().user();
        if (me == null) return false;
        return boardMembers.stream()
                .filter(m -> m.user() != null && Objects.equals(m.user().id(), me.id()))
                .map(BoardMemberResponse::role)
                .anyMatch(r -> r == BoardRole.OWNER || r == BoardRole.EDITOR);
    }

    private Optional<UUID> pickMember(String dialogTitle, List<BoardMemberResponse> members) {
        if (members.isEmpty()) {
            Dialogs.error(I18n.t("common.info"), I18n.t("card.assignee.noMembers"));
            return Optional.empty();
        }

        var list = new ListView<BoardMemberResponse>();
        list.getItems().setAll(members);
        list.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(BoardMemberResponse m, boolean empty) {
                super.updateItem(m, empty);
                if (empty || m == null || m.user() == null) { setText(null); return; }
                var u = m.user();
                setText(Optional.ofNullable(u.displayName()).orElse(u.username()));
            }
        });
        list.setPrefHeight(200);

        var result = new UUID[1];
        var dialog = new Dialog<ButtonType>();
        dialog.setTitle(dialogTitle);
        dialog.initOwner(router.stage());
        dialog.getDialogPane().setContent(new VBox(10, list));
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        var okNode = dialog.getDialogPane().lookupButton(ButtonType.OK);
        list.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, sel) -> okNode.setDisable(sel == null));
        okNode.setDisable(true);
        dialog.showAndWait().ifPresent(bt -> {
            if (bt == ButtonType.OK) {
                var sel = list.getSelectionModel().getSelectedItem();
                if (sel != null && sel.user() != null) result[0] = sel.user().id();
            }
        });
        return Optional.ofNullable(result[0]);
    }

    private void applyAssignee(UUID assigneeId) {
        if (card == null) return;
        String title = titleField.getText() == null || titleField.getText().isBlank()
                ? (card.title() != null ? card.title() : "") : titleField.getText().trim();
        var req = new UpdateCardRequest(title, card.description(), card.priority(),
                card.dueDate(), assigneeId, card.tester() != null ? card.tester().id() : null,
                card.version(), null, null);
        setBusy(true);
        FxAsync.run(() -> services.cardApi().update(cardId, req),
                v -> { changed = true; reloadCard(); },
                err -> handleError("card.assignee.assignError", err));
    }

    private void applyTester(UUID testerId) {
        if (card == null) return;
        String title = titleField.getText() == null || titleField.getText().isBlank()
                ? (card.title() != null ? card.title() : "") : titleField.getText().trim();
        var req = new UpdateCardRequest(title, card.description(), card.priority(),
                card.dueDate(), card.assignee() != null ? card.assignee().id() : null,
                testerId, card.version(), null, null);
        setBusy(true);
        FxAsync.run(() -> services.cardApi().update(cardId, req),
                v -> { changed = true; reloadCard(); },
                err -> handleError("card.tester.assignError", err));
    }

    private void reloadCard() {
        setBusy(true);
        FxAsync.run(this::fetchAll, this::applyState,
                err -> handleError("card.loadError", err));
    }

    // ── Helpers ─────────────────────────────────────────────────

    private void setBusy(boolean busy) {
        saveButton.setDisable(busy);
        deleteButton.setDisable(busy);
        statusLabel.setText(busy ? I18n.t("common.loading") : "");
    }

    private void handleError(String key, Throwable err) {
        setBusy(false);
        if (err instanceof AuthExpiredException) { services.session().clear(); router.showLogin(); return; }
        String msg = err instanceof ApiException api && api.problem() != null
                ? api.problem().detail() : err.getMessage();
        Dialogs.error(I18n.t("common.error"), I18n.t(key, msg != null ? msg : ""));
    }
}
