package ambatusong.ui.common;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.SwingWorker;

public final class Async {

    private Async() {
    }

    // jalanin task di background
    public static <T> void run(Callable<T> task,
                               Consumer<T> onSuccess,
                               Consumer<Exception> onError) {
        run(task, onSuccess, onError, () -> { });
    }

    public static <T> void run(Callable<T> task,
                               Consumer<T> onSuccess,
                               Consumer<Exception> onError,
                               Runnable always) {

        new SwingWorker<T, Void>() {

            @Override
            protected T doInBackground() throws Exception {
                return task.call();
            }

            @Override
            protected void done() {
                try {
                    onSuccess.accept(get());
                } catch (ExecutionException e) {
                    onError.accept(unwrap(e));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    onError.accept(e);
                } finally {
                    always.run();
                }
            }
        }.execute();
    }

    private static Exception unwrap(ExecutionException e) {
        Throwable cause = e.getCause();
        return cause instanceof Exception ex ? ex : e;
    }
}
