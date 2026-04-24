package ru.diplom.client.view;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.DataFormat;
import javafx.scene.input.MouseButton;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.diplom.client.api.ApiException;
import ru.diplom.client.api.AuthExpiredException;
import ru.diplom.client.model.Priority;
import ru.diplom.client.model.board.BoardDetailResponse;
import ru.diplom.client.model.card.CardResponse;
import ru.diplom.client.model.column.ColumnResponse;
import ru.diplom.client.model.label.LabelResponse;
import ru.diplom.client.session.Services;
import ru.diplom.client.util.Dialogs;
import ru.diplom.client.util.FxAsync;
import ru.diplom.client.util.I18n;
import ru.diplom.client.ws.BoardSocket;

import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Экран доски: отображение, CRUD колонок/карточек, drag-and-drop карточек
 * между колонками. STOMP и real-time — следующий этап.
 */
public class BoardController {

    private static final Logger log = LoggerFactory.getLogger(BoardController.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    /** Kastомный формат Dragboard для переноса UUID карточки. */
    private static final DataFormat CARD_ID_FORMAT = getOrCreateFormat("application/x-kanban-card-id");

    private final SceneRouter router;
    private final Services services;

    private UUID boardId;
    private BoardSocket boardSocket;
    private volatile long reloadScheduledAt = 0L;
    private BoardDetailResponse currentBoard;

    @FXML private Button backButton;
    @FXML private Label titleLabel;
    @FXML private Label membersLabel;
    @FXML private Button refreshButton;
    @FXML private Button addColumnButton;
    @FXML private Button activityButton;
    @FXML private Button membersButton;
    @FXML private Label statusLabel;
    @FXML private Label wsStatusLabel;
    @FXML private HBox columnsBox;
    @FXML private Label emptyLabel;

    public BoardController(SceneRouter router, Services services) {
        this.router = router;
        this.services = services;
    }

    public void setBoardId(UUID boardId) {
        this.boardId = boardId;
        connectSocket();
    }

    private void connectSocket() {
        disconnectSocket();
        if (boardId == null || !services.session().isAuthenticated()) return;
        boardSocket = new BoardSocket(services.api(), services.session());
        boardSocket.connect(boardId,
                event -> {
                    log.debug("Board event received: {}", event.type());
                    // Дебаунс 250 мс: при серии событий (bulk-move и т.п.)
                    // делаем один loadBoard, а не пять.
                    long now = System.currentTimeMillis();
                    reloadScheduledAt = now;
                    scheduleDebouncedReload(now);
                },
                err -> Platform.runLater(() -> statusLabel.setText(I18n.t("board.ws.error"))),
                state -> Platform.runLater(() -> updateWsState(state)));
    }

    private void updateWsState(BoardSocket.State state) {
        if (wsStatusLabel == null) return;
        wsStatusLabel.getStyleClass().removeAll("ws-connected", "ws-connecting", "ws-disconnected");
        switch (state) {
            case CONNECTING -> {
                wsStatusLabel.setText("\u25CF  " + I18n.t("board.ws.connecting"));
                wsStatusLabel.getStyleClass().add("ws-connecting");
            }
            case CONNECTED -> {
                wsStatusLabel.setText("\u25CF  " + I18n.t("board.ws.connected"));
                wsStatusLabel.getStyleClass().add("ws-connected");
                statusLabel.setText("");
            }
            case DISCONNECTED -> {
                wsStatusLabel.setText("\u25CF  " + I18n.t("board.ws.disconnected"));
                wsStatusLabel.getStyleClass().add("ws-disconnected");
            }
        }
    }

    private void scheduleDebouncedReload(long stamp) {
        var t = new Thread(() -> {
            try { Thread.sleep(250); } catch (InterruptedException ignored) { return; }
            if (reloadScheduledAt == stamp) {
                Platform.runLater(this::loadBoard);
            }
        }, "board-reload-debounce");
        t.setDaemon(true);
        t.start();
    }

    private void disconnectSocket() {
        if (boardSocket != null) {
            try { boardSocket.disconnect(); } catch (RuntimeException ignored) {}
            boardSocket = null;
        }
    }

    @FXML
    public void initialize() {
        emptyLabel.setVisible(false);
        emptyLabel.setManaged(false);
    }

    public void loadBoard() {
        if (boardId == null) return;
        setBusy(true, I18n.t("board.loading"));
        FxAsync.run(
                () -> services.boardApi().getDetail(boardId),
                this::render,
                this::handleError);
    }

    private void render(BoardDetailResponse board) {
        this.currentBoard = board;
        titleLabel.setText(board.name() == null ? "" : board.name());
        membersLabel.setText(I18n.t("board.members") + ": "
                + (board.members() == null ? 0 : board.members().size()));
        columnsBox.getChildren().clear();
        var cols = board.columns() == null ? List.<ColumnResponse>of() : board.columns();
        if (cols.isEmpty()) {
            emptyLabel.setVisible(true);
            emptyLabel.setManaged(true);
        } else {
            emptyLabel.setVisible(false);
            emptyLabel.setManaged(false);
            cols.stream()
                    .sorted(Comparator.comparingDouble(ColumnResponse::position))
                    .forEach(col -> columnsBox.getChildren().add(buildColumn(col)));
        }
        setBusy(false, "");
    }

    private VBox buildColumn(ColumnResponse col) {
        var header = new HBox();
        header.getStyleClass().add("column-header");
        var title = new Label(col.name() == null ? "" : col.name());
        title.getStyleClass().add("column-title");
        var spacer = new Region();
        HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);
        var count = new Label(String.valueOf(col.cards() == null ? 0 : col.cards().size()));
        count.getStyleClass().add("column-count");

        var menu = new MenuButton(I18n.t("column.menu"));
        menu.getStyleClass().add("column-menu");
        var miRename = new MenuItem(I18n.t("column.rename"));
        miRename.setOnAction(e -> onRenameColumn(col));
        var miDelete = new MenuItem(I18n.t("column.delete"));
        miDelete.setOnAction(e -> onDeleteColumn(col));
        menu.getItems().addAll(miRename, miDelete);

        header.getChildren().addAll(title, spacer, count, menu);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setSpacing(8);

        var wipLabel = new Label();
        wipLabel.getStyleClass().add("hint");
        if (col.wipLimit() != null && col.wipLimit() > 0) {
            int size = col.cards() == null ? 0 : col.cards().size();
            wipLabel.setText(I18n.t("board.wip", size, col.wipLimit()));
            if (size > col.wipLimit()) wipLabel.getStyleClass().add("error-label");
        } else {
            wipLabel.setManaged(false);
            wipLabel.setVisible(false);
        }

        var rawCards = col.cards() == null ? List.<CardResponse>of() : col.cards();
        var sortedCards = rawCards.stream()
                .sorted(Comparator.comparingDouble(CardResponse::position))
                .toList();

        var cardsBox = new VBox(6);
        cardsBox.getStyleClass().add("cards-box");
        cardsBox.setMinHeight(40);
        VBox.setVgrow(cardsBox, javafx.scene.layout.Priority.ALWAYS);

        if (sortedCards.isEmpty()) {
            var empty = new Label(I18n.t("board.cards.empty"));
            empty.getStyleClass().add("hint");
            cardsBox.getChildren().add(empty);
        } else {
            for (int i = 0; i < sortedCards.size(); i++) {
                cardsBox.getChildren().add(buildCardNode(col, sortedCards, i));
            }
        }

        installColumnDropTarget(cardsBox, col, sortedCards);

        var cardsScroll = new ScrollPane(cardsBox);
        cardsScroll.setFitToWidth(true);
        cardsScroll.getStyleClass().add("cards-scroll");
        cardsScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(cardsScroll, javafx.scene.layout.Priority.ALWAYS);

        var addCardButton = new Button(I18n.t("board.addCard"));
        addCardButton.getStyleClass().add("column-add-card");
        addCardButton.setMaxWidth(Double.MAX_VALUE);
        addCardButton.setOnAction(e -> onAddCard(col));

        var column = new VBox(8, header, wipLabel, cardsScroll, addCardButton);
        column.getStyleClass().add("column");
        column.setPadding(new Insets(10, 10, 10, 10));
        column.setMinWidth(260);
        column.setPrefWidth(280);
        column.setMaxWidth(320);
        return column;
    }

    private Node buildCardNode(ColumnResponse col, List<CardResponse> sortedCards, int index) {
        var c = sortedCards.get(index);

        var title = new Label(c.title());
        title.getStyleClass().add("card-title");
        title.setWrapText(true);
        HBox.setHgrow(title, javafx.scene.layout.Priority.ALWAYS);

        var statusMenu = buildStatusMenu(col, c.id());
        var cardHeader = new HBox(6, title, statusMenu);
        cardHeader.setAlignment(Pos.TOP_LEFT);

        var metaBox = new HBox(6);
        metaBox.setAlignment(Pos.CENTER_LEFT);
        metaBox.getChildren().add(priorityBadge(c.priority()));

        if (c.dueDate() != null) {
            var due = new Label(c.dueDate().format(DATE_FMT));
            due.getStyleClass().add("due-date");
            metaBox.getChildren().add(due);
        }
        if (c.assignee() != null) {
            var who = new Label(c.assignee().displayName() != null
                    ? c.assignee().displayName()
                    : c.assignee().username());
            who.getStyleClass().add("assignee");
            metaBox.getChildren().add(who);
        }
        if (c.commentCount() > 0) {
            var cm = new Label("\uD83D\uDCAC " + c.commentCount());
            cm.getStyleClass().add("hint");
            metaBox.getChildren().add(cm);
        }

        var labelsBox = new FlowPane(4, 4);
        if (c.labels() != null) {
            for (LabelResponse l : c.labels()) {
                labelsBox.getChildren().add(labelChip(l));
            }
        }

        var box = new VBox(6, cardHeader);
        if (!labelsBox.getChildren().isEmpty()) box.getChildren().add(labelsBox);
        box.getChildren().add(metaBox);
        box.getStyleClass().add("card");
        box.setPadding(new Insets(8));

        // Двойной клик → открыть детали
        box.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2) {
                openCard(c);
            }
        });

        // DnD: источник
        box.setOnDragDetected(e -> {
            var db = box.startDragAndDrop(TransferMode.MOVE);
            var content = new ClipboardContent();
            content.put(CARD_ID_FORMAT, c.id().toString());
            db.setContent(content);
            box.getStyleClass().add("card-dragging");
            e.consume();
        });
        box.setOnDragDone(e -> {
            box.getStyleClass().remove("card-dragging");
            e.consume();
        });

        // DnD: цель — дроп ПОВЕРХ карточки: вставляем ДО (верхняя половина) или ПОСЛЕ (нижняя)
        box.setOnDragOver(e -> {
            if (e.getDragboard().hasContent(CARD_ID_FORMAT)) {
                e.acceptTransferModes(TransferMode.MOVE);
                boolean before = e.getY() < box.getHeight() / 2.0;
                box.getStyleClass().removeAll("drop-before", "drop-after");
                box.getStyleClass().add(before ? "drop-before" : "drop-after");
            }
            e.consume();
        });
        box.setOnDragExited(e -> {
            box.getStyleClass().removeAll("drop-before", "drop-after");
            e.consume();
        });
        box.setOnDragDropped(e -> {
            var db = e.getDragboard();
            box.getStyleClass().removeAll("drop-before", "drop-after");
            if (db.hasContent(CARD_ID_FORMAT)) {
                UUID draggedId;
                try {
                    draggedId = UUID.fromString((String) db.getContent(CARD_ID_FORMAT));
                } catch (RuntimeException ex) {
                    e.setDropCompleted(false);
                    e.consume();
                    return;
                }
                boolean before = e.getY() < box.getHeight() / 2.0;
                double pos = computePositionAround(sortedCards, index, before, draggedId);
                if (!Objects.equals(draggedId, c.id())) {
                    moveCard(draggedId, col.id(), pos);
                }
                e.setDropCompleted(true);
            } else {
                e.setDropCompleted(false);
            }
            e.consume();
        });

        return box;
    }

    private void installColumnDropTarget(VBox cardsBox, ColumnResponse col, List<CardResponse> sortedCards) {
        cardsBox.setOnDragOver(e -> {
            if (e.getDragboard().hasContent(CARD_ID_FORMAT)) {
                e.acceptTransferModes(TransferMode.MOVE);
                cardsBox.getStyleClass().add("drop-target");
            }
            e.consume();
        });
        cardsBox.setOnDragExited(e -> {
            cardsBox.getStyleClass().remove("drop-target");
            e.consume();
        });
        cardsBox.setOnDragDropped(e -> {
            var db = e.getDragboard();
            cardsBox.getStyleClass().remove("drop-target");
            if (db.hasContent(CARD_ID_FORMAT)) {
                UUID draggedId;
                try {
                    draggedId = UUID.fromString((String) db.getContent(CARD_ID_FORMAT));
                } catch (RuntimeException ex) {
                    e.setDropCompleted(false);
                    e.consume();
                    return;
                }
                double pos = sortedCards.isEmpty()
                        ? 1024.0
                        : sortedCards.get(sortedCards.size() - 1).position() + 1024.0;
                // Избегаем no-op: карточка уже последняя в этой колонке.
                boolean alreadyLast = !sortedCards.isEmpty()
                        && Objects.equals(sortedCards.get(sortedCards.size() - 1).id(), draggedId);
                if (!alreadyLast) {
                    moveCard(draggedId, col.id(), pos);
                }
                e.setDropCompleted(true);
            } else {
                e.setDropCompleted(false);
            }
            e.consume();
        });
    }

    /**
     * Считает позицию вставки рядом с {@code index} (до — если before=true, иначе после).
     * Если в расчёт попадает сама перетаскиваемая карточка — пропускаем её.
     */
    private double computePositionAround(List<CardResponse> cards, int index,
                                         boolean before, UUID draggedId) {
        int insertAt = before ? index : index + 1;
        // Соседи слева/справа, минуя саму карточку.
        CardResponse left = null;
        for (int i = insertAt - 1; i >= 0; i--) {
            if (!Objects.equals(cards.get(i).id(), draggedId)) {
                left = cards.get(i);
                break;
            }
        }
        CardResponse right = null;
        for (int i = insertAt; i < cards.size(); i++) {
            if (!Objects.equals(cards.get(i).id(), draggedId)) {
                right = cards.get(i);
                break;
            }
        }
        if (left == null && right == null) return 1024.0;
        if (left == null) return right.position() - 1024.0;
        if (right == null) return left.position() + 1024.0;
        return (left.position() + right.position()) / 2.0;
    }

    /** Меню смены статуса карточки: все колонки доски; текущая отмечена и задизейблена. */
    private MenuButton buildStatusMenu(ColumnResponse currentCol, UUID cardId) {
        var menu = new MenuButton("⇄");   // ⇄
        menu.getStyleClass().add("card-status-menu");

        if (currentBoard == null) return menu;

        currentBoard.columns().stream()
                .sorted(Comparator.comparingDouble(ColumnResponse::position))
                .forEach(col -> {
                    var item = new MenuItem(col.name() == null ? "—" : col.name());
                    if (Objects.equals(col.id(), currentCol.id())) {
                        item.setText("✓  " + item.getText());
                        item.setDisable(true);
                    } else {
                        item.setOnAction(e -> {
                            var cards = col.cards() == null ? List.<CardResponse>of() : col.cards();
                            double pos = cards.isEmpty() ? 1024.0
                                    : cards.stream().mapToDouble(CardResponse::position).max().orElse(0) + 1024.0;
                            moveCard(cardId, col.id(), pos);
                        });
                    }
                    menu.getItems().add(item);
                });
        return menu;
    }

    private void moveCard(UUID cardId, UUID targetColumnId, double targetPosition) {
        setBusy(true, I18n.t("common.loading"));
        FxAsync.run(
                () -> services.cardApi().move(cardId, targetColumnId, targetPosition),
                updated -> loadBoard(),
                err -> {
                    // При ошибке просто перезагружаем доску — вернёт исходное состояние.
                    showSaveError("card.saveError", err);
                    loadBoard();
                });
    }

    @FXML
    private void onBack() {
        disconnectSocket();
        router.showBoards();
    }

    @FXML
    private void onRefresh() {
        loadBoard();
    }

    @FXML
    private void onActivity() {
        if (boardId == null) return;
        ActivityController.open(router, services, boardId);
    }

    @FXML
    private void onMembers() {
        if (boardId == null) return;
        var initial = currentBoard == null ? java.util.List.<ru.diplom.client.model.board.BoardMemberResponse>of()
                : currentBoard.members();
        MembersController.open(router, services, boardId, initial, changed -> {
            if (changed) loadBoard();
        });
    }

    @FXML
    private void onAddColumn() {
        var result = ColumnFormDialog.showCreate();
        if (result.isEmpty()) return;
        var r = result.get();
        setBusy(true, I18n.t("common.loading"));
        FxAsync.run(
                () -> services.columnApi().create(boardId, r.name(), r.wipLimit()),
                created -> loadBoard(),
                err -> showSaveError("column.saveError", err));
    }

    private void onRenameColumn(ColumnResponse col) {
        var result = ColumnFormDialog.showEdit(col.name(), col.wipLimit());
        if (result.isEmpty()) return;
        var r = result.get();
        setBusy(true, I18n.t("common.loading"));
        FxAsync.run(
                () -> services.columnApi().update(boardId, col.id(), r.name(), r.wipLimit()),
                updated -> loadBoard(),
                err -> showSaveError("column.saveError", err));
    }

    private void onDeleteColumn(ColumnResponse col) {
        var confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle(I18n.t("column.delete"));
        confirm.setHeaderText(I18n.t("column.deleteConfirm.header"));
        confirm.setContentText(I18n.t("column.deleteConfirm.content", col.name() == null ? "" : col.name()));
        confirm.getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
        Dialogs.applyStyle(confirm);
        Optional<ButtonType> chosen = confirm.showAndWait();
        if (chosen.isEmpty() || chosen.get() != ButtonType.OK) return;
        setBusy(true, I18n.t("common.loading"));
        FxAsync.run(
                () -> { services.columnApi().delete(boardId, col.id()); return null; },
                v -> loadBoard(),
                err -> showSaveError("column.deleteError", err));
    }

    private void onAddCard(ColumnResponse col) {
        var title = CardCreateDialog.show();
        if (title.isEmpty()) return;
        setBusy(true, I18n.t("common.loading"));
        FxAsync.run(
                () -> services.cardApi().create(col.id(), title.get(), null, null, null, null),
                created -> loadBoard(),
                err -> showSaveError("card.create.error", err));
    }

    private void openCard(CardResponse card) {
        CardDetailController.open(router, services, boardId, card.id(), changed -> {
            if (changed) loadBoard();
        });
    }

    private void showSaveError(String key, Throwable err) {
        setBusy(false, "");
        if (err instanceof AuthExpiredException) {
            disconnectSocket();
            services.session().clear();
            router.showLogin();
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

    private void handleError(Throwable err) {
        log.warn("Ошибка загрузки доски", err);
        setBusy(false, "");
        if (err instanceof AuthExpiredException) {
            disconnectSocket();
            services.session().clear();
            router.showLogin();
            return;
        }
        String msg;
        if (err instanceof ApiException api && api.problem() != null && api.problem().detail() != null) {
            msg = api.problem().detail();
        } else {
            msg = err.getMessage() == null ? err.getClass().getSimpleName() : err.getMessage();
        }
        Dialogs.error(I18n.t("common.error"), I18n.t("board.loadError", msg));
    }

    private void setBusy(boolean busy, String message) {
        refreshButton.setDisable(busy);
        backButton.setDisable(busy);
        addColumnButton.setDisable(busy);
        statusLabel.setText(message == null ? "" : message);
    }

    // ---------- Helpers ----------

    private Label priorityBadge(Priority p) {
        var label = new Label();
        if (p == null) {
            label.setText(I18n.t("board.priority.MEDIUM"));
            label.getStyleClass().addAll("priority-badge", "priority-MEDIUM");
        } else {
            label.setText(I18n.t("board.priority." + p.name()));
            label.getStyleClass().addAll("priority-badge", "priority-" + p.name());
        }
        return label;
    }

    private Label labelChip(LabelResponse l) {
        var chip = new Label(l.name());
        chip.getStyleClass().add("label-chip");
        if (l.color() != null && !l.color().isBlank()) {
            chip.setStyle("-fx-background-color:" + l.color() + "; -fx-text-fill: white;");
        }
        return chip;
    }

    private static DataFormat getOrCreateFormat(String mime) {
        var existing = DataFormat.lookupMimeType(mime);
        return existing != null ? existing : new DataFormat(mime);
    }
}
