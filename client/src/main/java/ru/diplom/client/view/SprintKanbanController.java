package ru.diplom.client.view;

import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import ru.diplom.client.api.ApiException;
import ru.diplom.client.api.AuthExpiredException;
import ru.diplom.client.model.Priority;
import ru.diplom.client.model.card.CardResponse;
import ru.diplom.client.model.card.UpdateCardRequest;
import ru.diplom.client.model.column.ColumnResponse;
import ru.diplom.client.model.label.LabelResponse;
import ru.diplom.client.model.sprint.SprintBoardResponse;
import ru.diplom.client.model.sprint.SprintStatus;
import ru.diplom.client.session.Services;
import ru.diplom.client.util.Dialogs;
import ru.diplom.client.util.FxAsync;
import ru.diplom.client.util.I18n;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class SprintKanbanController {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final int URGENT_DAYS = 3;

    private final SceneRouter router;
    private final Services services;

    private UUID sprintId;
    private SprintBoardResponse currentBoard;

    @FXML private Button backButton;
    @FXML private Label sprintNameLabel;
    @FXML private Label boardNameLabel;
    @FXML private Button refreshButton;
    @FXML private Button completeButton;
    @FXML private Label statusLabel;
    @FXML private HBox columnsBox;
    @FXML private Label emptyLabel;

    public SprintKanbanController(SceneRouter router, Services services) {
        this.router = router;
        this.services = services;
    }

    public void setSprintId(UUID sprintId) {
        this.sprintId = sprintId;
    }

    @FXML
    public void initialize() {
        emptyLabel.setVisible(false);
        emptyLabel.setManaged(false);
    }

    public void loadBoard() {
        if (sprintId == null) return;
        setBusy(true);
        FxAsync.run(
                () -> services.sprintApi().getSprintBoard(sprintId),
                this::render,
                err -> handleError("board.loadError", err));
    }

    private void render(SprintBoardResponse board) {
        this.currentBoard = board;
        sprintNameLabel.setText(board.sprintName());
        boardNameLabel.setText("  [" + board.boardName() + "]");
        completeButton.setDisable(board.sprintStatus() != SprintStatus.ACTIVE);

        columnsBox.getChildren().clear();
        boolean allEmpty = board.columns().stream().allMatch(c -> c.cards() == null || c.cards().isEmpty());
        emptyLabel.setVisible(allEmpty);
        emptyLabel.setManaged(allEmpty);

        board.columns().stream()
                .sorted(Comparator.comparingDouble(ColumnResponse::position))
                .forEach(col -> columnsBox.getChildren().add(buildColumn(col)));

        setBusy(false);
    }

    private VBox buildColumn(ColumnResponse col) {
        var titleLbl = new Label(col.name());
        titleLbl.getStyleClass().add("column-title");
        var spacer = new Region();
        HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);
        var count = new Label(String.valueOf(col.cards() == null ? 0 : col.cards().size()));
        count.getStyleClass().add("column-count");
        var header = new HBox(8, titleLbl, spacer, count);
        header.getStyleClass().add("column-header");
        header.setAlignment(Pos.CENTER_LEFT);

        // Сортировка: горящие (просрочены или срок ≤ URGENT_DAYS дней) — наверх, остальные по позиции
        LocalDate today = LocalDate.now();
        boolean done = isDoneColumn(col.name());
        List<CardResponse> sortedCards = col.cards() == null ? List.of()
                : col.cards().stream()
                    .sorted(Comparator
                        .<CardResponse, Integer>comparing(c -> isUrgent(c, today) && !done ? 0 : 1)
                        .thenComparingDouble(CardResponse::position))
                    .toList();

        var cardsBox = new VBox(6);
        cardsBox.getStyleClass().add("cards-box");
        cardsBox.setMinHeight(40);
        VBox.setVgrow(cardsBox, javafx.scene.layout.Priority.ALWAYS);

        if (sortedCards.isEmpty()) {
            var hint = new Label(I18n.t("board.cards.empty"));
            hint.getStyleClass().add("hint");
            cardsBox.getChildren().add(hint);
        } else {
            for (CardResponse c : sortedCards) {
                cardsBox.getChildren().add(buildCard(c, today, done));
            }
        }

        var scroll = new ScrollPane(cardsBox);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("cards-scroll");
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, javafx.scene.layout.Priority.ALWAYS);

        var addBtn = new Button(I18n.t("board.addCard"));
        addBtn.getStyleClass().add("add-card-btn");
        addBtn.setMaxWidth(Double.MAX_VALUE);
        addBtn.setOnAction(e -> onAddCard());

        var column = new VBox(8, header, scroll, addBtn);
        column.getStyleClass().add("column");
        column.setPadding(new Insets(10));
        column.setMinWidth(260);
        column.setPrefWidth(280);
        column.setMaxWidth(320);
        return column;
    }

    private boolean isUrgent(CardResponse c, LocalDate today) {
        if (c.dueDate() == null) return false;
        return !c.dueDate().isAfter(today.plusDays(URGENT_DAYS));
    }

    private Node buildCard(CardResponse c, LocalDate today, boolean done) {
        var titleLbl = new Label(c.title());
        titleLbl.getStyleClass().add("card-title");
        titleLbl.setWrapText(true);
        HBox.setHgrow(titleLbl, javafx.scene.layout.Priority.ALWAYS);

        var spLabel = c.storyPoints() != null
                ? new Label(c.storyPoints() + " SP") : new Label();
        spLabel.getStyleClass().add("sprint-sp-badge");

        var cardHeader = new HBox(6, titleLbl, spLabel);
        cardHeader.setAlignment(Pos.TOP_LEFT);

        var metaBox = new HBox(6);
        metaBox.setAlignment(Pos.CENTER_LEFT);
        metaBox.getChildren().add(priorityBadge(c.priority()));
        if (c.dueDate() != null) {
            var due = new Label(c.dueDate().format(DATE_FMT));
            due.getStyleClass().add("due-date");
            if (isUrgent(c, today) && !done) {
                due.getStyleClass().add("due-date-urgent");
            }
            metaBox.getChildren().add(due);
        }
        if (c.assignee() != null) {
            var who = new Label(c.assignee().displayName() != null
                    ? c.assignee().displayName() : c.assignee().username());
            who.getStyleClass().add("assignee");
            metaBox.getChildren().add(who);
        }
        if (c.tester() != null) {
            var testerLbl = new Label("🧪 " + (c.tester().displayName() != null
                    ? c.tester().displayName() : c.tester().username()));
            testerLbl.getStyleClass().add("tester-badge");
            metaBox.getChildren().add(testerLbl);
        }

        var labelsBox = new javafx.scene.layout.FlowPane(4, 4);
        if (c.labels() != null) c.labels().forEach(l -> labelsBox.getChildren().add(labelChip(l)));

        var box = new VBox(6, cardHeader);
        if (!labelsBox.getChildren().isEmpty()) box.getChildren().add(labelsBox);
        box.getChildren().add(metaBox);
        box.getStyleClass().add("card");
        if (isUrgent(c, today) && !done) {
            box.getStyleClass().add("card-urgent");
        }
        box.setPadding(new Insets(8));

        box.setOnMouseClicked(e -> {
            if (e.getButton() == javafx.scene.input.MouseButton.PRIMARY && e.getClickCount() == 1) {
                router.showCardPage(c.id(), currentBoard.boardId(),
                        () -> router.showSprintKanban(sprintId));
            }
        });

        return box;
    }

    private void onAddCard() {
        // Step 1: pick a board
        List<ru.diplom.client.model.board.BoardResponse> boards;
        try {
            boards = services.boardApi().getBoards();
        } catch (Exception ex) {
            Dialogs.error(I18n.t("common.error"), ex.getMessage());
            return;
        }
        if (boards.isEmpty()) {
            Dialogs.error(I18n.t("common.error"), I18n.t("sprint.addCard.noBoards"));
            return;
        }

        var boardCombo = new ComboBox<ru.diplom.client.model.board.BoardResponse>();
        boardCombo.getItems().addAll(boards);
        boardCombo.setConverter(new javafx.util.StringConverter<>() {
            public String toString(ru.diplom.client.model.board.BoardResponse b) { return b == null ? "" : b.name(); }
            public ru.diplom.client.model.board.BoardResponse fromString(String s) { return null; }
        });
        boardCombo.setPromptText(I18n.t("sprint.addCard.selectBoard"));
        boardCombo.setPrefWidth(300);
        boardCombo.getSelectionModel().selectFirst();

        var step1 = new Dialog<ru.diplom.client.model.board.BoardResponse>();
        step1.setTitle(I18n.t("sprint.addCard.title"));
        step1.setHeaderText(I18n.t("sprint.addCard.selectBoard"));
        step1.getDialogPane().setContent(boardCombo);
        step1.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        step1.initOwner(router.stage());
        step1.setResultConverter(bt -> bt == ButtonType.OK ? boardCombo.getValue() : null);

        Optional<ru.diplom.client.model.board.BoardResponse> boardOpt = step1.showAndWait();
        if (boardOpt.isEmpty() || boardOpt.get() == null) return;
        var selectedBoard = boardOpt.get();

        // Step 2: load columns of that board, pick column + type title
        ru.diplom.client.model.board.BoardDetailResponse detail;
        try {
            detail = services.boardApi().getDetail(selectedBoard.id());
        } catch (Exception ex) {
            Dialogs.error(I18n.t("common.error"), ex.getMessage());
            return;
        }

        List<ColumnResponse> columns = detail.columns() == null ? List.of() : detail.columns()
                .stream().sorted(Comparator.comparingDouble(ColumnResponse::position)).toList();
        if (columns.isEmpty()) {
            Dialogs.error(I18n.t("common.error"), I18n.t("sprint.addCard.noColumns"));
            return;
        }

        var titleField = new TextField();
        titleField.setPromptText(I18n.t("card.create.placeholder"));
        titleField.setPrefWidth(300);

        var colCombo = new ComboBox<ColumnResponse>();
        colCombo.getItems().addAll(columns);
        colCombo.setConverter(new javafx.util.StringConverter<>() {
            public String toString(ColumnResponse c) { return c == null ? "" : c.name(); }
            public ColumnResponse fromString(String s) { return null; }
        });
        colCombo.setPromptText(I18n.t("sprint.addCard.selectColumn"));
        colCombo.setPrefWidth(300);
        colCombo.getSelectionModel().selectFirst();

        var form = new VBox(10, new Label(I18n.t("card.title")), titleField,
                new Label(I18n.t("sprint.addCard.selectColumn")), colCombo);
        form.setPadding(new Insets(8));

        var step2 = new Dialog<ButtonType>();
        step2.setTitle(I18n.t("sprint.addCard.title"));
        step2.setHeaderText(I18n.t("board.card.add"));
        step2.getDialogPane().setContent(form);
        step2.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        step2.initOwner(router.stage());

        var okNode = step2.getDialogPane().lookupButton(ButtonType.OK);
        okNode.setDisable(true);
        titleField.textProperty().addListener((obs, o, n) -> okNode.setDisable(n == null || n.isBlank()));

        Optional<ButtonType> step2Result = step2.showAndWait();
        if (step2Result.isEmpty() || step2Result.get() != ButtonType.OK) return;

        String title = titleField.getText().trim();
        ColumnResponse targetCol = colCombo.getValue();
        if (targetCol == null) return;

        setBusy(true);
        FxAsync.run(
                () -> {
                    var card = services.cardApi().create(targetCol.id(), title, null, null, null, null);
                    services.cardApi().update(card.id(),
                            new UpdateCardRequest(null, null, null, null, null, null, card.version(), null, sprintId));
                    return null;
                },
                v -> {
                    loadBoard();
                    Dialogs.info(I18n.t("common.info"), I18n.t("card.created"));
                },
                err -> handleError("card.saveError", err));
    }

    @FXML
    private void onBack() {
        router.showSprintBoard();
    }

    @FXML
    private void onRefresh() {
        loadBoard();
    }

    @FXML
    private void onComplete() {
        var confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle(I18n.t("sprint.complete"));
        confirm.setHeaderText(I18n.t("sprint.complete.confirm.header"));
        confirm.setContentText(I18n.t("sprint.complete.confirm.content"));
        confirm.initOwner(router.stage());
        confirm.showAndWait().ifPresent(bt -> {
            if (bt != ButtonType.OK) return;
            setBusy(true);
            FxAsync.run(
                    () -> services.sprintApi().completeSprint(sprintId),
                    result -> {
                        String msg = I18n.t("sprint.complete.done",
                                result.nextSprint().name(),
                                result.completedSprint().name());
                        var info = new Alert(Alert.AlertType.INFORMATION);
                        info.setTitle(I18n.t("sprint.complete"));
                        info.setHeaderText(I18n.t("sprint.complete.done.header"));
                        info.setContentText(msg);
                        info.initOwner(router.stage());
                        info.showAndWait();
                        router.showSprintBoard();
                    },
                    err -> handleError("sprint.completeError", err));
        });
    }

    private void setBusy(boolean busy) {
        refreshButton.setDisable(busy);
        backButton.setDisable(busy);
        completeButton.setDisable(busy);
        statusLabel.setText(busy ? I18n.t("common.loading") : "");
    }

    private void handleError(String key, Throwable err) {
        setBusy(false);
        if (err instanceof AuthExpiredException) { services.session().clear(); router.showLogin(); return; }
        String msg = err instanceof ApiException api && api.problem() != null
                ? api.problem().detail() : err.getMessage();
        Dialogs.error(I18n.t("common.error"), I18n.t(key, msg));
    }

    private Label priorityBadge(Priority p) {
        var lbl = new Label(p != null ? I18n.t("board.priority." + p.name()) : I18n.t("board.priority.MEDIUM"));
        lbl.getStyleClass().addAll("priority-badge", "priority-" + (p != null ? p.name() : "MEDIUM"));
        return lbl;
    }

    private Label labelChip(LabelResponse l) {
        var chip = new Label(l.name());
        chip.getStyleClass().add("label-chip");
        if (l.color() != null && !l.color().isBlank())
            chip.setStyle("-fx-background-color:" + l.color() + ";-fx-text-fill:white;");
        return chip;
    }

    private static boolean isDoneColumn(String name) {
        if (name == null) return false;
        String low = name.toLowerCase();
        return low.contains("готов") || low.equals("done");
    }
}
