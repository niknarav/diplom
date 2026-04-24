package ru.diplom.client.util;

import javafx.concurrent.Task;

import java.util.concurrent.Callable;
import java.util.function.Consumer;

/**
 * Хелпер: запускает блокирующую работу в фоне и возвращает результат в
 * JavaFX-потоке через {@code onSuccess}/{@code onError}.
 */
public final class FxAsync {

    private FxAsync() {}

    public static <T> Task<T> run(Callable<T> work, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        var task = new Task<T>() {
            @Override
            protected T call() throws Exception {
                return work.call();
            }
        };
        task.setOnSucceeded(e -> {
            if (onSuccess != null) onSuccess.accept(task.getValue());
        });
        task.setOnFailed(e -> {
            if (onError != null) onError.accept(task.getException());
        });
        var t = new Thread(task, "fx-async");
        t.setDaemon(true);
        t.start();
        return task;
    }
}
