package ru.diplom.client.view;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.diplom.client.api.ApiException;
import ru.diplom.client.model.ticket.TicketType;
import ru.diplom.client.session.Services;
import ru.diplom.client.util.FxAsync;
import ru.diplom.client.util.I18n;

public class LoginController {

    private static final Logger log = LoggerFactory.getLogger(LoginController.class);

    private final SceneRouter router;
    private final Services services;

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;
    @FXML private Button submitButton;
    @FXML private Button noAccountButton;
    @FXML private Button resetPasswordButton;

    public LoginController(SceneRouter router, Services services) {
        this.router = router;
        this.services = services;
    }

    @FXML
    public void initialize() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }

    @FXML
    private void onSubmit(ActionEvent event) {
        var username = usernameField.getText() == null ? "" : usernameField.getText().trim();
        var password = passwordField.getText() == null ? "" : passwordField.getText();
        if (username.isEmpty() || password.isEmpty()) {
            showError(I18n.t("login.error.invalidCredentials"));
            return;
        }
        setBusy(true);
        FxAsync.run(
                () -> services.authApi().login(username, password),
                auth -> {
                    services.session().set(auth);
                    log.info("Вход выполнен: {} (role={})",
                            auth.user().username(), auth.user().role());
                    setBusy(false);
                    router.showBoards();
                },
                err -> {
                    setBusy(false);
                    handleLoginError(err);
                }
        );
    }

    @FXML
    private void onNoAccount(ActionEvent event) {
        SubmitTicketDialog.open(router.stage(), services, TicketType.NEW_ACCOUNT);
    }

    @FXML
    private void onResetPassword(ActionEvent event) {
        SubmitTicketDialog.open(router.stage(), services, TicketType.RESET_PASSWORD);
    }

    private void handleLoginError(Throwable err) {
        log.warn("Ошибка входа: {}", err.toString());
        if (err instanceof ApiException api) {
            if (api.statusCode() == 401 || api.statusCode() == 400) {
                showError(I18n.t("login.error.invalidCredentials"));
                return;
            }
            showError(api.problem() != null && api.problem().detail() != null
                    ? api.problem().detail()
                    : "HTTP " + api.statusCode());
            return;
        }
        showError(I18n.t("login.error.network"));
    }

    private void showError(String text) {
        errorLabel.setText(text);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void setBusy(boolean busy) {
        submitButton.setDisable(busy);
        usernameField.setDisable(busy);
        passwordField.setDisable(busy);
        if (busy) {
            errorLabel.setVisible(false);
            errorLabel.setManaged(false);
        }
    }
}
