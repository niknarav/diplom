package ru.diplom.client.view;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import ru.diplom.client.session.Services;
import ru.diplom.client.util.I18n;

import java.io.IOException;
import java.net.URL;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Переключает сцены главного окна. Каждый контроллер получает ссылку
 * на Services и на router через controllerFactory: сначала пробуется
 * конструктор {@code (SceneRouter, Services)}, затем дефолтный плюс
 * {@link RouterAware#init}.
 */
public class SceneRouter {

    private final Stage stage;
    private final Services services;

    public SceneRouter(Stage stage, Services services) {
        this.stage = stage;
        this.services = services;
    }

    public Stage stage() {
        return stage;
    }

    public Services services() {
        return services;
    }

    public void showLogin() {
        loadAndSet("/ru/diplom/client/view/login.fxml", null);
    }

    public void showBoards() {
        stage.setMaximized(true);
        loadAndSet("/ru/diplom/client/view/dashboard.fxml", null);
    }

    public void showAdmin() {
        loadAndSet("/ru/diplom/client/view/admin.fxml", null);
    }

    public void showTickets() {
        stage.setMaximized(true);
        loadAndSet("/ru/diplom/client/view/tickets.fxml", null);
    }

    public void showMyCards() {
        loadAndSet("/ru/diplom/client/view/my-cards.fxml", null);
    }

    public void showSprintBoard() {
        stage.setMaximized(true);
        loadAndSet("/ru/diplom/client/view/sprint-board.fxml", null);
    }

    public void showCardPage(UUID cardId, UUID boardId, Runnable onBack) {
        loadAndSet("/ru/diplom/client/view/card-page.fxml", controller -> {
            if (controller instanceof CardPageController cp) {
                cp.init(cardId, boardId, onBack);
                cp.loadCard();
            }
        });
    }

    public void showSprintKanban(UUID sprintId) {
        stage.setMaximized(true);
        loadAndSet("/ru/diplom/client/view/sprint-kanban.fxml", controller -> {
            if (controller instanceof SprintKanbanController skc) {
                skc.setSprintId(sprintId);
                skc.loadBoard();
            }
        });
    }

    public void showBacklog() {
        stage.setMaximized(true);
        loadAndSet("/ru/diplom/client/view/backlog.fxml", null);
    }

    public void showBoard(UUID boardId) {
        loadAndSet("/ru/diplom/client/view/board.fxml", controller -> {
            if (controller instanceof BoardController bc) {
                bc.setBoardId(boardId);
                bc.loadBoard();
            }
        });
    }

    private void loadAndSet(String fxmlPath, Consumer<Object> afterLoad) {
        try {
            URL url = getClass().getResource(fxmlPath);
            if (url == null) throw new IOException("FXML не найден: " + fxmlPath);
            var loader = new FXMLLoader(url, I18n.bundle());
            loader.setControllerFactory(this::createController);
            Parent root = loader.load();
            Scene scene = stage.getScene();
            if (scene == null) {
                scene = new Scene(root);
                var css = getClass().getResource("/ru/diplom/client/css/app.css");
                if (css != null) scene.getStylesheets().add(css.toExternalForm());
                stage.setScene(scene);
            } else {
                scene.setRoot(root);
            }
            stage.setTitle(I18n.t("app.title"));
            if (afterLoad != null) afterLoad.accept(loader.getController());
            if (!stage.isShowing()) stage.show();
        } catch (IOException e) {
            throw new RuntimeException("Не удалось загрузить " + fxmlPath + ": " + e.getMessage(), e);
        }
    }

    private Object createController(Class<?> type) {
        try {
            try {
                var ctor = type.getConstructor(SceneRouter.class, Services.class);
                return ctor.newInstance(this, services);
            } catch (NoSuchMethodException ignore) {}
            var def = type.getDeclaredConstructor();
            def.setAccessible(true);
            var instance = def.newInstance();
            if (instance instanceof RouterAware aware) {
                aware.init(this, services);
            }
            return instance;
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Не удалось создать контроллер " + type.getName(), e);
        }
    }

    /** Опциональный интерфейс контроллера без двухаргументного конструктора. */
    public interface RouterAware {
        void init(SceneRouter router, Services services);
    }
}
