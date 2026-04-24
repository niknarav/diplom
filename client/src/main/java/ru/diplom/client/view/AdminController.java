package ru.diplom.client.view;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.diplom.client.api.ApiException;
import ru.diplom.client.api.AuthExpiredException;
import ru.diplom.client.model.UserRole;
import ru.diplom.client.model.auth.UserResponse;
import ru.diplom.client.session.Services;
import ru.diplom.client.util.Dialogs;
import ru.diplom.client.util.FxAsync;
import ru.diplom.client.util.I18n;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

public class AdminController {

    private static final Logger log = LoggerFactory.getLogger(AdminController.class);

    private static final DateTimeFormatter CREATED_AT_FMT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final SceneRouter router;
    private final Services services;

    private final ObservableList<UserResponse> items = FXCollections.observableArrayList();

    @FXML private Label titleLabel;
    @FXML private Button backButton;
    @FXML private Button refreshButton;
    @FXML private Button createButton;
    @FXML private Button deleteButton;
    @FXML private Label statusLabel;
    @FXML private Label emptyLabel;
    @FXML private Label formErrorLabel;

    @FXML private TextField usernameField;
    @FXML private TextField emailField;
    @FXML private TextField displayNameField;
    @FXML private PasswordField passwordField;
    @FXML private ChoiceBox<UserRole> roleBox;

    @FXML private TableView<UserResponse> usersTable;
    @FXML private TableColumn<UserResponse, String> colUsername;
    @FXML private TableColumn<UserResponse, String> colEmail;
    @FXML private TableColumn<UserResponse, String> colDisplayName;
    @FXML private TableColumn<UserResponse, UserRole> colRole;
    @FXML private TableColumn<UserResponse, String> colCreated;

    public AdminController(SceneRouter router, Services services) {
        this.router = router;
        this.services = services;
    }

    @FXML
    public void initialize() {
        roleBox.getItems().setAll(UserRole.USER, UserRole.ADMIN);
        roleBox.setValue(UserRole.USER);
        roleBox.setConverter(new StringConverter<>() {
            @Override public String toString(UserRole r) {
                return r == null ? "" : I18n.t("admin.role." + r.name());
            }
            @Override public UserRole fromString(String s) { return null; }
        });

        colUsername.setCellValueFactory(c ->
                new ReadOnlyStringWrapper(c.getValue().username()));
        colEmail.setCellValueFactory(c ->
                new ReadOnlyStringWrapper(c.getValue().email()));
        colDisplayName.setCellValueFactory(c ->
                new ReadOnlyStringWrapper(c.getValue().displayName() == null ? "" : c.getValue().displayName()));
        colRole.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().role()));
        colRole.setCellFactory(col -> new javafx.scene.control.TableCell<>() {
            @Override
            protected void updateItem(UserRole item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : I18n.t("admin.role." + item.name()));
            }
        });
        colCreated.setCellValueFactory(c -> {
            var at = c.getValue().createdAt();
            if (at == null) return new ReadOnlyStringWrapper("");
            var local = LocalDateTime.ofInstant(at, ZoneId.systemDefault());
            return new ReadOnlyStringWrapper(CREATED_AT_FMT.format(local));
        });

        usersTable.setItems(items);
        usersTable.getSelectionModel().selectedItemProperty().addListener(
                (obs, old, sel) -> updateDeleteButton(sel));
        updateDeleteButton(null);

        formErrorLabel.setText("");
        reload();
    }

    private void updateDeleteButton(UserResponse selected) {
        var currentUser = services.session().user();
        boolean canDelete = selected != null
                && (currentUser == null || !selected.id().equals(currentUser.id()));
        deleteButton.setDisable(!canDelete);
    }

    private void setBusy(boolean busy, String message) {
        createButton.setDisable(busy);
        refreshButton.setDisable(busy);
        backButton.setDisable(busy);
        if (busy) {
            deleteButton.setDisable(true);
        } else {
            updateDeleteButton(usersTable.getSelectionModel().getSelectedItem());
        }
        statusLabel.setText(message == null ? "" : message);
    }

    private void reload() {
        setBusy(true, I18n.t("common.loading"));
        FxAsync.run(
                () -> services.adminApi().listUsers(),
                list -> {
                    items.setAll(list);
                    boolean empty = list.isEmpty();
                    emptyLabel.setVisible(empty);
                    emptyLabel.setManaged(empty);
                    setBusy(false, "");
                },
                err -> {
                    setBusy(false, "");
                    handleError(err, I18n.t("admin.loadError", errorMessage(err)));
                });
    }

    @FXML
    private void onRefresh() {
        reload();
    }

    @FXML
    private void onBack() {
        router.showBoards();
    }

    @FXML
    private void onCreate() {
        formErrorLabel.setText("");
        var username = trim(usernameField.getText());
        var email = trim(emailField.getText());
        var displayName = trim(displayNameField.getText());
        var password = passwordField.getText();
        var role = roleBox.getValue();

        String validation = validate(username, email, displayName, password, role);
        if (validation != null) {
            formErrorLabel.setText(validation);
            return;
        }

        setBusy(true, I18n.t("common.loading"));
        FxAsync.run(
                () -> services.adminApi().createUser(username, email, password, displayName, role),
                created -> {
                    items.add(created);
                    emptyLabel.setVisible(false);
                    emptyLabel.setManaged(false);
                    usersTable.getSelectionModel().select(created);
                    clearForm();
                    setBusy(false, "");
                },
                err -> {
                    setBusy(false, "");
                    handleError(err, I18n.t("admin.createError", errorMessage(err)));
                });
    }

    private String validate(String username, String email, String displayName,
                            String password, UserRole role) {
        if (username == null || username.length() < 3 || username.length() > 30) {
            return I18n.t("admin.validation.username");
        }
        if (email == null || email.isBlank() || !email.contains("@")) {
            return I18n.t("admin.validation.email");
        }
        if (displayName == null || displayName.isBlank() || displayName.length() > 50) {
            return I18n.t("admin.validation.displayName");
        }
        if (password == null || password.length() < 6 || password.length() > 100) {
            return I18n.t("admin.validation.password");
        }
        if (role == null) {
            return I18n.t("admin.validation.role");
        }
        return null;
    }

    private void clearForm() {
        usernameField.clear();
        emailField.clear();
        displayNameField.clear();
        passwordField.clear();
        roleBox.setValue(UserRole.USER);
        formErrorLabel.setText("");
    }

    @FXML
    private void onDelete() {
        var sel = usersTable.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        var currentUser = services.session().user();
        if (currentUser != null && sel.id().equals(currentUser.id())) {
            Dialogs.warning(I18n.t("common.warning"), I18n.t("admin.cannotDeleteSelf"));
            return;
        }

        var confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle(I18n.t("common.warning"));
        confirm.setHeaderText(I18n.t("admin.deleteConfirm.header"));
        confirm.setContentText(I18n.t("admin.deleteConfirm.content",
                sel.displayName() == null || sel.displayName().isBlank() ? sel.username() : sel.displayName()));
        confirm.getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
        Dialogs.applyStyle(confirm);
        Optional<ButtonType> answer = confirm.showAndWait();
        if (answer.isEmpty() || answer.get() != ButtonType.OK) return;

        setBusy(true, I18n.t("common.loading"));
        FxAsync.run(
                () -> { services.adminApi().deleteUser(sel.id()); return null; },
                v -> {
                    items.remove(sel);
                    boolean empty = items.isEmpty();
                    emptyLabel.setVisible(empty);
                    emptyLabel.setManaged(empty);
                    setBusy(false, "");
                },
                err -> {
                    setBusy(false, "");
                    handleError(err, I18n.t("admin.deleteError", errorMessage(err)));
                });
    }

    private void handleError(Throwable err, String fallbackMessage) {
        log.warn("Ошибка в админ-панели", err);
        if (err instanceof AuthExpiredException) {
            services.session().clear();
            router.showLogin();
            Dialogs.warning(I18n.t("common.warning"), I18n.t("login.error.invalidCredentials"));
            return;
        }
        Dialogs.error(I18n.t("common.error"), fallbackMessage);
    }

    private static String errorMessage(Throwable err) {
        if (err instanceof ApiException api && api.problem() != null && api.problem().detail() != null) {
            return api.problem().detail();
        }
        return err.getMessage() == null ? err.getClass().getSimpleName() : err.getMessage();
    }

    private static String trim(String s) {
        return s == null ? null : s.trim();
    }
}
