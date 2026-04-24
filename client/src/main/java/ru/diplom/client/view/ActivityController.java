package ru.diplom.client.view;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import ru.diplom.client.api.ApiException;
import ru.diplom.client.model.ActivityAction;
import ru.diplom.client.model.activity.ActivityResponse;
import ru.diplom.client.session.Services;
import ru.diplom.client.util.Dialogs;
import ru.diplom.client.util.FxAsync;
import ru.diplom.client.util.I18n;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

/** Модалка «История доски» — лента активности. */
public final class ActivityController {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final Stage stage;
    private final Services services;
    private final UUID boardId;

    private final ListView<ActivityResponse> listView = new ListView<>();
    private final Button refreshButton = new Button(I18n.t("boards.refresh"));
    private final Button closeButton = new Button(I18n.t("common.close"));
    private final Label statusLabel = new Label();

    public static void open(SceneRouter router, Services services, UUID boardId) {
        new ActivityController(router, services, boardId).show();
    }

    private ActivityController(SceneRouter router, Services services, UUID boardId) {
        this.services = services;
        this.boardId = boardId;

        this.stage = new Stage();
        stage.initOwner(router.stage());
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle(I18n.t("activity.title"));

        listView.setCellFactory(lv -> new ActivityCell());
        refreshButton.setOnAction(e -> reload());
        closeButton.setOnAction(e -> stage.close());

        stage.setScene(new Scene(buildRoot(), 560, 480));
        var css = getClass().getResource("/ru/diplom/client/css/app.css");
        if (css != null) stage.getScene().getStylesheets().add(css.toExternalForm());
    }

    private void show() {
        reload();
        stage.show();
    }

    private javafx.scene.Parent buildRoot() {
        var spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        var bottom = new HBox(6, statusLabel, spacer, refreshButton, closeButton);
        bottom.setAlignment(Pos.CENTER_LEFT);
        statusLabel.getStyleClass().add("hint");

        var root = new VBox(10, new Label(I18n.t("activity.title")), listView, bottom);
        root.setPadding(new Insets(14));
        VBox.setVgrow(listView, Priority.ALWAYS);
        root.getStyleClass().add("activity-root");
        return root;
    }

    private void reload() {
        statusLabel.setText(I18n.t("common.loading"));
        FxAsync.run(
                () -> services.boardApi().getActivity(boardId, 100),
                items -> {
                    listView.setItems(FXCollections.observableArrayList(
                            items == null ? List.of() : items));
                    statusLabel.setText("");
                },
                err -> {
                    statusLabel.setText("");
                    String msg;
                    if (err instanceof ApiException api && api.problem() != null && api.problem().detail() != null) {
                        msg = api.problem().detail();
                    } else {
                        msg = err.getMessage() == null ? err.getClass().getSimpleName() : err.getMessage();
                    }
                    Dialogs.error(I18n.t("common.error"), I18n.t("activity.loadError", msg));
                });
    }

    private static final class ActivityCell extends ListCell<ActivityResponse> {
        @Override
        protected void updateItem(ActivityResponse a, boolean empty) {
            super.updateItem(a, empty);
            if (empty || a == null) { setText(null); setGraphic(null); return; }
            var user = a.user() == null ? "?" :
                    (a.user().displayName() != null ? a.user().displayName() : a.user().username());
            var action = a.action() == null ? "" : I18n.t("activity.action." + a.action().name());
            var when = a.createdAt() == null ? "" :
                    FMT.format(a.createdAt().atZone(ZoneId.systemDefault()));
            var header = new Label(user + "  ·  " + action + "  ·  " + when);
            header.getStyleClass().add("card-title");
            var sub = new Label(a.details() == null ? "" : a.details());
            sub.getStyleClass().add("hint");
            sub.setWrapText(true);
            setText(null);
            setGraphic(new VBox(2, header, sub));
        }
    }
}
