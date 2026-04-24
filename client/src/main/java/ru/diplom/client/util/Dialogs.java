package ru.diplom.client.util;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;

public final class Dialogs {

    private Dialogs() {}

    /** Подключает app.css к DialogPane — без этого модалки используют
     * системную тему (на macOS dark mode фон становится чёрным). */
    public static void applyStyle(Dialog<?> dialog) {
        if (dialog == null) return;
        applyStyle(dialog.getDialogPane());
    }

    public static void applyStyle(DialogPane pane) {
        if (pane == null) return;
        var css = Dialogs.class.getResource("/ru/diplom/client/css/app.css");
        if (css != null && !pane.getStylesheets().contains(css.toExternalForm())) {
            pane.getStylesheets().add(css.toExternalForm());
        }
    }

    public static void error(String header, String message) {
        runOnFx(() -> show(AlertType.ERROR, I18n.t("common.error"), header, message));
    }

    public static void info(String header, String message) {
        runOnFx(() -> show(AlertType.INFORMATION, I18n.t("common.info"), header, message));
    }

    public static void warning(String header, String message) {
        runOnFx(() -> show(AlertType.WARNING, I18n.t("common.warning"), header, message));
    }

    private static void show(AlertType type, String title, String header, String message) {
        var alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(message);
        applyStyle(alert);
        alert.showAndWait();
    }

    private static void runOnFx(Runnable r) {
        if (Platform.isFxApplicationThread()) r.run();
        else Platform.runLater(r);
    }
}
