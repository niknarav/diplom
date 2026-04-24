package ru.diplom.client;

import javafx.application.Application;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.diplom.client.api.ApiException;
import ru.diplom.client.api.AuthExpiredException;
import ru.diplom.client.config.AppConfig;
import ru.diplom.client.session.Services;
import ru.diplom.client.util.Dialogs;
import ru.diplom.client.util.I18n;
import ru.diplom.client.view.SceneRouter;

public class ClientApplication extends Application {

    private static final Logger log = LoggerFactory.getLogger(ClientApplication.class);

    private Services services;

    @Override
    public void init() {
        var config = AppConfig.load();
        this.services = new Services(config);
        log.info("Клиент запускается. baseUrl={}", config.serverBaseUrl());
        Thread.setDefaultUncaughtExceptionHandler(ClientApplication::onUncaught);
    }

    @Override
    public void start(Stage stage) {
        stage.setMinWidth(540);так
        stage.setMinHeight(420);
        var router = new SceneRouter(stage, services);
        router.showLogin();
    }

    public static void main(String[] args) {
        launch(args);
    }

    /** Фолбэк: перехватывает всё, что не отловили сами контроллеры. */
    private static void onUncaught(Thread thread, Throwable err) {
        log.error("Необработанная ошибка в потоке {}", thread.getName(), err);
        if (err instanceof AuthExpiredException) return; // перехватится контроллером
        String detail;
        if (err instanceof ApiException api && api.problem() != null && api.problem().detail() != null) {
            detail = api.problem().detail();
        } else {
            detail = err.getMessage() == null ? err.getClass().getSimpleName() : err.getMessage();
        }
        Dialogs.error(I18n.t("common.error"), detail);
    }
}
