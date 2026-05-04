package ru.diplom.client.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import ru.diplom.client.api.ApiException;
import ru.diplom.client.model.ticket.CreateTicketRequest;
import ru.diplom.client.model.ticket.TicketType;
import ru.diplom.client.session.Services;
import ru.diplom.client.util.FxAsync;
import ru.diplom.client.util.I18n;

/**
 * Модальное окно подачи заявки.
 * Гость (с экрана входа): NEW_ACCOUNT / RESET_PASSWORD, логин вводится вручную.
 * Авторизованный пользователь: только INQUIRY, логин подставляется автоматически.
 */
public final class SubmitTicketDialog {

    public static void open(Stage owner, Services services, TicketType preselectedType) {
        new SubmitTicketDialog(owner, services, preselectedType, null).show();
    }

    public static void openInquiry(Stage owner, Services services) {
        var user = services.session().user();
        var username = user != null ? (user.username() != null ? user.username() : "") : "";
        new SubmitTicketDialog(owner, services, TicketType.INQUIRY, username).show();
    }

    // ── fields ────────────────────────────────────────────────────────────────

    private final Stage stage;
    private final Services services;
    private final String lockedUsername;

    private final ChoiceBox<TicketType> typeBox     = new ChoiceBox<>();
    private final TextField  usernameField           = new TextField();
    private final TextField  contactField            = new TextField();
    private final TextArea   commentArea             = new TextArea();
    private final Button     submitButton            = new Button(I18n.t("ticket.submit"));
    private final Button     cancelButton            = new Button(I18n.t("common.cancel"));
    private final Label      statusLabel             = new Label();
    private final Label      successIcon             = new Label("✓");

    private SubmitTicketDialog(Stage owner, Services services,
                               TicketType preselectedType, String lockedUsername) {
        this.services       = services;
        this.lockedUsername = lockedUsername;

        stage = new Stage();
        stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle(I18n.t("ticket.dialog.title"));
        stage.setResizable(false);

        if (lockedUsername != null) {
            typeBox.getItems().setAll(TicketType.INQUIRY);
            typeBox.setValue(TicketType.INQUIRY);
            typeBox.setDisable(true);
            usernameField.setText(lockedUsername);
            usernameField.setEditable(false);
            usernameField.setDisable(true);
        } else {
            typeBox.getItems().setAll(TicketType.NEW_ACCOUNT, TicketType.RESET_PASSWORD);
            typeBox.setValue(preselectedType != null ? preselectedType : TicketType.NEW_ACCOUNT);
        }

        typeBox.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(TicketType t) {
                return t == null ? "" : I18n.t("ticket.type." + t.name());
            }
            @Override public TicketType fromString(String s) { return null; }
        });

        usernameField.setPromptText(I18n.t("ticket.username.hint"));
        contactField .setPromptText(I18n.t("ticket.contact.hint"));
        commentArea  .setPromptText(I18n.t("ticket.comment.hint"));
        commentArea.setPrefRowCount(4);
        commentArea.setWrapText(true);

        submitButton.setOnAction(e -> onSubmit());
        cancelButton.setOnAction(e -> stage.close());

        stage.setScene(new Scene(buildRoot(), 460, 500));
        var css = getClass().getResource("/ru/diplom/client/css/app.css");
        if (css != null) stage.getScene().getStylesheets().add(css.toExternalForm());
    }

    private javafx.scene.Parent buildRoot() {

        // ── Dark header ────────────────────────────────────────────────────────
        var logoIcon = new Label("▦");
        logoIcon.setStyle("-fx-font-size:18px; -fx-text-fill:#3b82f6;");

        var titleLbl = new Label(I18n.t("ticket.dialog.title"));
        titleLbl.setStyle("-fx-font-size:16px; -fx-font-weight:bold; -fx-text-fill:white;");

        var spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        typeBox.getStyleClass().add("ticket-dialog-typebox");
        typeBox.setMaxWidth(Double.MAX_VALUE);

        var headerLeft = new HBox(10, logoIcon, titleLbl);
        headerLeft.setAlignment(Pos.CENTER_LEFT);

        var header = new VBox(10, headerLeft, buildTypeRow());
        header.setStyle("-fx-background-color:#1e293b;");
        header.setPadding(new Insets(18, 20, 18, 20));

        // ── Form body ──────────────────────────────────────────────────────────
        var body = new VBox(16);
        body.setPadding(new Insets(20, 24, 8, 24));
        body.setStyle("-fx-background-color:white;");

        body.getChildren().addAll(
                field(I18n.t("ticket.username"),
                        I18n.t("ticket.username.hint") + (lockedUsername == null ? " *" : ""),
                        usernameField),
                field(I18n.t("ticket.contact"),
                        I18n.t("ticket.contact.hint"),
                        contactField),
                commentField()
        );

        // ── Success banner (скрыт изначально) ─────────────────────────────────
        successIcon.setStyle("-fx-font-size:24px; -fx-text-fill:#065f46;");
        successIcon.setVisible(false);
        successIcon.setManaged(false);

        var successText = new Label(I18n.t("ticket.submitted"));
        successText.setWrapText(true);
        successText.setStyle("-fx-text-fill:#065f46; -fx-font-size:13px;");
        var successBanner = new HBox(12, successIcon, successText);
        successBanner.setAlignment(Pos.CENTER_LEFT);
        successBanner.setStyle("-fx-background-color:#d1fae5; -fx-background-radius:8; -fx-padding:12 16 12 16;");
        successBanner.setVisible(false);
        successBanner.setManaged(false);

        // Статус ошибки
        statusLabel.getStyleClass().add("error-label");
        statusLabel.setWrapText(true);

        body.getChildren().addAll(statusLabel, successBanner);

        // ── Bottom bar ─────────────────────────────────────────────────────────
        submitButton.getStyleClass().add("primary-button");
        submitButton.setPadding(new Insets(8, 20, 8, 20));
        cancelButton.setPadding(new Insets(8, 16, 8, 16));

        var btnSpacer = new Region();
        HBox.setHgrow(btnSpacer, Priority.ALWAYS);
        var buttons = new HBox(8, btnSpacer, cancelButton, submitButton);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        buttons.setPadding(new Insets(14, 24, 18, 24));
        buttons.setStyle("-fx-background-color:white; -fx-border-color:#e5e7eb transparent transparent transparent; -fx-border-width:1 0 0 0;");

        // Сохраняем ссылки чтобы управлять ими из onSubmit
        body.getProperties().put("successBanner", successBanner);

        VBox.setVgrow(body, Priority.ALWAYS);
        return new VBox(header, body, buttons);
    }

    /** Строка с типом заявки — в шапке. */
    private HBox buildTypeRow() {
        var typeLbl = new Label(I18n.t("ticket.type"));
        typeLbl.setStyle("-fx-text-fill:#94a3b8; -fx-font-size:12px;");
        typeBox.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(typeBox, Priority.ALWAYS);
        var row = new HBox(10, typeLbl, typeBox);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    /** Вертикальный блок: label + hint + control. */
    private VBox field(String label, String hint, Control control) {
        var lbl = new Label(label);
        lbl.setStyle("-fx-font-weight:bold; -fx-font-size:12px; -fx-text-fill:#374151;");

        control.setMaxWidth(Double.MAX_VALUE);
        control.getStyleClass().add("login-field");

        var box = new VBox(5, lbl, control);
        if (hint != null && !hint.isBlank()) {
            var hintLbl = new Label(hint);
            hintLbl.setStyle("-fx-font-size:11px; -fx-text-fill:#9ca3af;");
            box.getChildren().add(hintLbl);
        }
        return box;
    }

    /** Поле комментария (TextArea занимает больше места). */
    private VBox commentField() {
        var lbl = new Label(I18n.t("ticket.comment"));
        lbl.setStyle("-fx-font-weight:bold; -fx-font-size:12px; -fx-text-fill:#374151;");

        commentArea.setMaxWidth(Double.MAX_VALUE);
        commentArea.setStyle(
                "-fx-background-color:white; -fx-border-color:#d1d5db; " +
                "-fx-border-radius:8; -fx-background-radius:8; -fx-font-size:13px;");
        VBox.setVgrow(commentArea, Priority.ALWAYS);

        return new VBox(5, lbl, commentArea);
    }

    private void show() { stage.show(); }

    private void onSubmit() {
        var type     = typeBox.getValue();
        var username = trim(usernameField.getText());
        var contact  = trim(contactField.getText());
        var comment  = trim(commentArea.getText());

        if (username.isEmpty()) {
            statusLabel.setText(I18n.t("ticket.username.required"));
            return;
        }
        statusLabel.setText("");

        setBusy(true);
        FxAsync.run(
                () -> services.ticketApi().createTicket(
                        new CreateTicketRequest(type, username,
                                contact.isEmpty() ? null : contact,
                                comment.isEmpty() ? null : comment)),
                result -> {
                    setBusy(false);
                    statusLabel.setText("");
                    submitButton.setDisable(true);
                    cancelButton.setText(I18n.t("common.close"));

                    // показываем успех
                    successIcon.setVisible(true);
                    successIcon.setManaged(true);
                    var scene = stage.getScene();
                    if (scene != null) {
                        var banner = findSuccessBanner(scene.getRoot());
                        if (banner != null) {
                            banner.setVisible(true);
                            banner.setManaged(true);
                        }
                    }
                },
                err -> {
                    setBusy(false);
                    String msg;
                    if (err instanceof ApiException api
                            && api.problem() != null
                            && api.problem().detail() != null) {
                        msg = api.problem().detail();
                    } else {
                        msg = err.getMessage() == null ? err.getClass().getSimpleName() : err.getMessage();
                    }
                    statusLabel.setText(I18n.t("ticket.submitError", msg));
                });
    }

    private void setBusy(boolean busy) {
        submitButton.setDisable(busy);
        contactField.setDisable(busy);
        commentArea.setDisable(busy);
        if (lockedUsername == null) {
            usernameField.setDisable(busy);
            typeBox.setDisable(busy);
        }
    }

    /** Ищем successBanner по дереву нод (хранится как property). */
    private static javafx.scene.Parent findSuccessBanner(javafx.scene.Parent root) {
        for (var node : root.getChildrenUnmodifiable()) {
            if (node instanceof javafx.scene.Parent p) {
                var val = p.getProperties().get("successBanner");
                if (val instanceof javafx.scene.Parent banner) return banner;
                var found = findSuccessBanner(p);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
