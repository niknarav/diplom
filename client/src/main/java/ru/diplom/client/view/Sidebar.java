package ru.diplom.client.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.*;
import ru.diplom.client.api.ApiException;
import ru.diplom.client.session.Services;
import ru.diplom.client.util.FxAsync;
import ru.diplom.client.util.I18n;

/** Строит боковую панель навигации и возвращает готовый VBox. */
public final class Sidebar {

    public enum Page { BOARDS, MY_CARDS, ADMIN, TICKETS, SPRINTS, BACKLOG }

    private Sidebar() {}

    public static VBox build(SceneRouter router, Services services, Page activePage) {
        // ── Logo ──────────────────────────────────────────────────────
        var logoIcon = new Label("▦");
        logoIcon.getStyleClass().add("sidebar-logo-icon");
        var logoText = new Label("Канбан");
        logoText.getStyleClass().add("sidebar-logo-text");
        var logoRow = new HBox(10, logoIcon, logoText);
        logoRow.getStyleClass().add("sidebar-logo-row");
        logoRow.setAlignment(Pos.CENTER_LEFT);
        logoRow.setPadding(new Insets(22, 20, 18, 20));

        // ── User info ─────────────────────────────────────────────────
        var user = services.session().user();
        String name = user != null
                ? (user.displayName() != null ? user.displayName() : user.username())
                : "?";
        String[] parts = name.trim().split("\\s+");
        var sb = new StringBuilder();
        for (int i = 0; i < Math.min(2, parts.length); i++) {
            if (!parts[i].isEmpty()) sb.append(Character.toUpperCase(parts[i].charAt(0)));
        }
        String initials = sb.length() > 0 ? sb.toString() : "?";

        var avatarLbl = new Label(initials);
        avatarLbl.getStyleClass().add("avatar-circle");
        var nameLbl = new Label(name);
        nameLbl.getStyleClass().add("sidebar-user-name");
        var roleLbl = new Label(services.session().isAdmin()
                ? I18n.t("admin.role.ADMIN") : I18n.t("admin.role.USER"));
        roleLbl.getStyleClass().add("sidebar-user-role");

        var userBox = new VBox(6, avatarLbl, nameLbl, roleLbl);
        userBox.getStyleClass().add("sidebar-user");
        userBox.setAlignment(Pos.CENTER);
        userBox.setPadding(new Insets(20, 0, 20, 0));

        // ── Navigation ────────────────────────────────────────────────
        boolean admin = services.session().isAdmin();

        var navBoards   = navBtn(I18n.t("boards.title"),   activePage == Page.BOARDS);
        var navMyCards  = navBtn(I18n.t("mycards.button"), activePage == Page.MY_CARDS);
        var navSprints  = navBtn(I18n.t("sprint.nav"),     activePage == Page.SPRINTS);
        var navBacklog  = navBtn(I18n.t("backlog.nav"),    activePage == Page.BACKLOG);
        var navAdmin    = navBtn(I18n.t("boards.admin"),   activePage == Page.ADMIN);
        var navTickets  = navBtn(I18n.t("admin.tickets"),  activePage == Page.TICKETS);

        navBoards .setOnAction(e -> router.showBoards());
        navMyCards.setOnAction(e -> router.showMyCards());
        navSprints.setOnAction(e -> router.showSprintBoard());
        navBacklog.setOnAction(e -> router.showBacklog());
        navAdmin  .setOnAction(e -> router.showAdmin());
        navTickets.setOnAction(e -> router.showTickets());

        navAdmin.setVisible(admin);   navAdmin.setManaged(admin);
        navTickets.setVisible(admin); navTickets.setManaged(admin);

        var navBox = new VBox(4, navBoards, navMyCards, navSprints, navBacklog, navAdmin, navTickets);
        navBox.setPadding(new Insets(12));

        // ── Bottom ────────────────────────────────────────────────────
        var spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        var inquiryBtn = new Button(I18n.t("ticket.inquiry.button"));
        inquiryBtn.getStyleClass().add("nav-btn-secondary");
        inquiryBtn.setMaxWidth(Double.MAX_VALUE);
        inquiryBtn.setVisible(!admin);
        inquiryBtn.setManaged(!admin);
        inquiryBtn.setOnAction(e -> SubmitTicketDialog.openInquiry(router.stage(), services));

        var logoutBtn = new Button(I18n.t("boards.logout"));
        logoutBtn.getStyleClass().add("nav-btn-logout");
        logoutBtn.setMaxWidth(Double.MAX_VALUE);
        logoutBtn.setOnAction(e -> {
            var rt = services.session().refreshToken();
            FxAsync.run(
                    () -> {
                        if (rt != null) {
                            try { services.authApi().logout(rt); } catch (ApiException ignored) {}
                        }
                        return null;
                    },
                    v   -> { services.session().clear(); router.showLogin(); },
                    err -> { services.session().clear(); router.showLogin(); });
        });

        var bottomBox = new VBox(8, inquiryBtn, logoutBtn);
        bottomBox.setPadding(new Insets(12, 12, 20, 12));

        var sep1 = new Separator(); sep1.getStyleClass().add("sidebar-divider");
        var sep2 = new Separator(); sep2.getStyleClass().add("sidebar-divider");
        var sep3 = new Separator(); sep3.getStyleClass().add("sidebar-divider");

        // ── Assemble ──────────────────────────────────────────────────
        var sidebar = new VBox(logoRow, sep1, userBox, sep2, navBox, spacer, sep3, bottomBox);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(230);
        sidebar.setMinWidth(230);
        sidebar.setMaxHeight(Double.MAX_VALUE);
        VBox.setVgrow(sidebar, Priority.ALWAYS);
        return sidebar;
    }

    private static Button navBtn(String text, boolean active) {
        var btn = new Button(text);
        btn.setMaxWidth(Double.MAX_VALUE);
        if (active) {
            btn.getStyleClass().addAll("nav-btn", "nav-btn-active");
        } else {
            btn.getStyleClass().add("nav-btn");
        }
        return btn;
    }
}
