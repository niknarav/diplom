package ru.diplom.client.view;

import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import ru.diplom.client.api.ApiException;
import ru.diplom.client.api.AuthExpiredException;
import ru.diplom.client.model.board.BoardResponse;
import ru.diplom.client.session.Services;
import ru.diplom.client.util.Dialogs;
import ru.diplom.client.util.FxAsync;
import ru.diplom.client.util.I18n;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class DashboardController {

    private static final String[] ACCENT_COLORS = {
            "#3b82f6", "#10b981", "#f59e0b", "#ef4444",
            "#8b5cf6", "#ec4899", "#06b6d4", "#84cc16",
            "#f97316", "#14b8a6"
    };

    private final SceneRouter router;
    private final Services services;

    private final List<BoardResponse> boards = new ArrayList<>();
    private int myTasksCount = 0;

    @FXML private Label avatarLabel;
    @FXML private Label sidebarNameLabel;
    @FXML private Label sidebarRoleLabel;
    @FXML private Button navSprintsBtn;
    @FXML private Button navBacklogBtn;
    @FXML private Button navAdminBtn;
    @FXML private Button navTicketsBtn;
    @FXML private Button inquiryBtn;
    @FXML private Label greetingLabel;
    @FXML private Label dateLabel;
    @FXML private HBox statsRow;
    @FXML private FlowPane boardsPane;
    @FXML private Label statusLabel;
    @FXML private Label emptyLabel;
    @FXML private Button createBoardBtn;
    @FXML private Button refreshBtn;

    public DashboardController(SceneRouter router, Services services) {
        this.router = router;
        this.services = services;
    }

    @FXML
    public void initialize() {
        setupUserInfo();
        setupGreeting();
        setupVisibility();
        loadData();
    }

    // ── Setup ─────────────────────────────────────────────────────────────────

    private void setupUserInfo() {
        var user = services.session().user();
        if (user == null) return;
        String name = user.displayName() != null ? user.displayName() : user.username();
        String initials = Arrays.stream(name.trim().split("\\s+"))
                .limit(2)
                .map(s -> String.valueOf(s.charAt(0)).toUpperCase())
                .reduce("", String::concat);
        if (initials.isEmpty()) initials = "?";
        avatarLabel.setText(initials);
        sidebarNameLabel.setText(name);
        sidebarRoleLabel.setText(services.session().isAdmin()
                ? I18n.t("admin.role.ADMIN") : I18n.t("admin.role.USER"));
    }

    private void setupGreeting() {
        var user = services.session().user();
        String name = user != null
                ? (user.displayName() != null ? user.displayName() : user.username())
                : "";
        int hour = LocalTime.now().getHour();
        String word = hour < 12
                ? I18n.t("dashboard.greeting.morning")
                : hour < 18 ? I18n.t("dashboard.greeting.afternoon")
                : I18n.t("dashboard.greeting.evening");
        greetingLabel.setText(word + ", " + name + "!");

        var now = LocalDate.now();
        var locale = new Locale("ru");
        String dow = now.getDayOfWeek().getDisplayName(TextStyle.FULL_STANDALONE, locale);
        dow = Character.toUpperCase(dow.charAt(0)) + dow.substring(1);
        String date = now.format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale));
        dateLabel.setText(dow + ", " + date);
    }

    private void setupVisibility() {
        boolean admin = services.session().isAdmin();
        navAdminBtn.setVisible(admin);
        navAdminBtn.setManaged(admin);
        navTicketsBtn.setVisible(admin);
        navTicketsBtn.setManaged(admin);
        inquiryBtn.setVisible(!admin);
        inquiryBtn.setManaged(!admin);
    }

    // ── Data loading ──────────────────────────────────────────────────────────

    private void loadData() {
        setBusy(true);
        FxAsync.run(
                () -> services.boardApi().getBoards(),
                list -> {
                    boards.clear();
                    boards.addAll(list);
                    renderBoards();
                    renderStats();
                    setBusy(false);
                },
                err -> {
                    setBusy(false);
                    handleError(err, I18n.t("boards.loadError", errorMessage(err)));
                });

        FxAsync.run(
                () -> services.cardApi().getMyAssignedCards(),
                list -> {
                    myTasksCount = list.size();
                    renderStats();
                },
                err -> { /* тихо игнорируем */ });
    }

    // ── Rendering ─────────────────────────────────────────────────────────────

    private void renderStats() {
        statsRow.getChildren().clear();
        statsRow.getChildren().addAll(
                makeStatCard(String.valueOf(boards.size()),
                        I18n.t("dashboard.stat.boards"), "#3b82f6", "▦"),
                makeStatCard(String.valueOf(myTasksCount),
                        I18n.t("dashboard.stat.myTasks"), "#10b981", "✓")
        );
    }

    private VBox makeStatCard(String value, String label, String color, String icon) {
        var iconLbl = new Label(icon);
        iconLbl.setStyle("-fx-font-size: 18px; -fx-text-fill: " + color + ";");

        var valueLbl = new Label(value);
        valueLbl.setStyle("-fx-font-size: 36px; -fx-font-weight: bold; -fx-text-fill: #1f2937;");

        var nameLbl = new Label(label);
        nameLbl.setStyle("-fx-font-size: 12px; -fx-text-fill: #6b7280;");

        var accent = new Region();
        accent.setPrefHeight(3);
        accent.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 2;");
        VBox.setMargin(accent, new Insets(8, 0, 0, 0));

        var card = new VBox(4, iconLbl, valueLbl, nameLbl, accent);
        card.getStyleClass().add("stat-card");
        card.setPadding(new Insets(18, 24, 18, 24));
        HBox.setHgrow(card, Priority.SOMETIMES);
        return card;
    }

    private void renderBoards() {
        boardsPane.getChildren().clear();
        boolean empty = boards.isEmpty();
        emptyLabel.setVisible(empty);
        emptyLabel.setManaged(empty);
        if (empty) return;

        for (int i = 0; i < boards.size(); i++) {
            boardsPane.getChildren().add(makeBoardTile(boards.get(i), i));
        }
    }

    private VBox makeBoardTile(BoardResponse board, int index) {
        String color = ACCENT_COLORS[index % ACCENT_COLORS.length];

        // Top color accent strip
        var accentBar = new Region();
        accentBar.setPrefHeight(5);
        accentBar.setStyle("-fx-background-color: " + color + ";"
                + "-fx-background-radius: 10 10 0 0;");

        // Title
        var titleLbl = new Label(board.name());
        titleLbl.getStyleClass().add("board-tile-title");
        titleLbl.setWrapText(true);
        titleLbl.setMaxWidth(Double.MAX_VALUE);

        // Description
        String desc = board.description() != null && !board.description().isBlank()
                ? board.description() : "";
        var descLbl = new Label(desc);
        descLbl.getStyleClass().add("board-tile-desc");
        descLbl.setWrapText(true);
        descLbl.setMaxHeight(40);
        descLbl.setVisible(!desc.isEmpty());
        descLbl.setManaged(!desc.isEmpty());

        // Stats (member count)
        int memberCnt = board.members() == null ? 0 : board.members().size();
        var membersLbl = new Label("👥  " + memberCnt
                + "  " + I18n.t("dashboard.stat.members"));
        membersLbl.getStyleClass().add("board-tile-meta");

        var statsRow = new HBox(membersLbl);
        statsRow.setAlignment(Pos.CENTER_LEFT);

        // Open button
        var openBtn = new Button(I18n.t("boards.open"));
        openBtn.getStyleClass().add("primary-button");
        openBtn.setOnAction(e -> router.showBoard(board.id()));
        HBox.setHgrow(openBtn, Priority.ALWAYS);
        openBtn.setMaxWidth(Double.MAX_VALUE);

        // Context menu (rename / delete)
        var menuBtn = new MenuButton("⋮");
        menuBtn.getStyleClass().add("column-menu");
        var renameItem = new MenuItem(I18n.t("boards.rename"));
        renameItem.setOnAction(e -> onRename(board));
        var deleteItem = new MenuItem(I18n.t("boards.delete"));
        deleteItem.setOnAction(e -> onDelete(board));
        menuBtn.getItems().addAll(renameItem, deleteItem);

        var actionsRow = new HBox(8, openBtn, menuBtn);
        actionsRow.setAlignment(Pos.CENTER_LEFT);

        var body = new VBox(10, titleLbl, descLbl, statsRow, actionsRow);
        body.setPadding(new Insets(14, 16, 16, 16));
        VBox.setVgrow(body, Priority.ALWAYS);

        var tile = new VBox(accentBar, body);
        tile.getStyleClass().add("board-tile");
        tile.setPrefWidth(270);
        tile.setMaxWidth(270);
        return tile;
    }

    // ── Actions ───────────────────────────────────────────────────────────────

    @FXML private void onRefresh()     { loadData(); }
    @FXML private void onNavBoards()   { /* уже здесь */ }
    @FXML private void onNavMyCards()  { router.showMyCards(); }
    @FXML private void onNavSprints()  { router.showSprintBoard(); }
    @FXML private void onNavBacklog()  { router.showBacklog(); }
    @FXML private void onNavAdmin()    { router.showAdmin(); }
    @FXML private void onNavTickets()  { router.showTickets(); }
    @FXML private void onInquiry()    { SubmitTicketDialog.openInquiry(router.stage(), services); }

    @FXML
    private void onCreate() {
        BoardFormDialog.showCreate().ifPresent(result -> {
            setBusy(true);
            FxAsync.run(
                    () -> services.boardApi().create(result.name(), result.description()),
                    created -> {
                        boards.add(created);
                        renderBoards();
                        renderStats();
                        setBusy(false);
                        Dialogs.info(I18n.t("common.info"), I18n.t("boards.created"));
                    },
                    err -> {
                        setBusy(false);
                        handleError(err, I18n.t("boards.saveError", errorMessage(err)));
                    });
        });
    }

    private void onRename(BoardResponse board) {
        BoardFormDialog.showEdit(board.name(), board.description()).ifPresent(result -> {
            setBusy(true);
            FxAsync.run(
                    () -> services.boardApi().update(board.id(), result.name(), result.description()),
                    updated -> {
                        int idx = boards.indexOf(board);
                        if (idx >= 0) boards.set(idx, updated);
                        renderBoards();
                        setBusy(false);
                    },
                    err -> {
                        setBusy(false);
                        handleError(err, I18n.t("boards.saveError", errorMessage(err)));
                    });
        });
    }

    private void onDelete(BoardResponse board) {
        var confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle(I18n.t("common.warning"));
        confirm.setHeaderText(I18n.t("boards.deleteConfirm.header"));
        confirm.setContentText(I18n.t("boards.deleteConfirm.content", board.name()));
        Dialogs.applyStyle(confirm);
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

        setBusy(true);
        FxAsync.run(
                () -> { services.boardApi().delete(board.id()); return null; },
                ignored -> {
                    boards.remove(board);
                    renderBoards();
                    renderStats();
                    setBusy(false);
                },
                err -> {
                    setBusy(false);
                    handleError(err, I18n.t("boards.deleteError", errorMessage(err)));
                });
    }

    @FXML
    private void onLogout() {
        var rt = services.session().refreshToken();
        setBusy(true);
        FxAsync.run(
                () -> {
                    if (rt != null) {
                        try { services.authApi().logout(rt); } catch (ApiException ignored) {}
                    }
                    return null;
                },
                ignored -> { services.session().clear(); router.showLogin(); },
                err    -> { services.session().clear(); router.showLogin(); });
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void setBusy(boolean busy) {
        createBoardBtn.setDisable(busy);
        refreshBtn.setDisable(busy);
        statusLabel.setText(busy ? I18n.t("common.loading") : "");
    }

    private void handleError(Throwable err, String fallbackMessage) {
        if (err instanceof AuthExpiredException) {
            services.session().clear();
            router.showLogin();
            Dialogs.warning(I18n.t("common.warning"), I18n.t("login.error.invalidCredentials"));
            return;
        }
        Dialogs.error(I18n.t("common.error"), fallbackMessage);
    }

    private static String errorMessage(Throwable err) {
        if (err instanceof ApiException api
                && api.problem() != null
                && api.problem().detail() != null) {
            return api.problem().detail();
        }
        return err.getMessage() == null ? err.getClass().getSimpleName() : err.getMessage();
    }
}
