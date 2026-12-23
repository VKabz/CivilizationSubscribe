package ru.vkabz.civilizationSubscribe.async;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Свой пул потоков для БД: не зависит от планировщика ядра, и при выключении плагина
 * можно дождаться начатых операций.
 */
public class AsyncExecutor implements Executor {
    private static final int THREADS = 8;

    private final ExecutorService pool = Executors.newFixedThreadPool(THREADS, task -> {
        Thread thread = new Thread(task, "CivilizationSubscribe-DB");
        thread.setDaemon(true);
        return thread;
    });

    @Override
    public void execute(Runnable command) {
        pool.execute(command);
    }

    public <T> CompletableFuture<T> supplyAsync(Supplier<T> supplier) {
        return CompletableFuture.supplyAsync(supplier, this);
    }

    public CompletableFuture<Void> runAsync(Runnable runnable) {
        return CompletableFuture.runAsync(runnable, this);
    }

    /** Дожидается начатых операций. false — не успели за 10 секунд. */
    public boolean close() {
        pool.shutdown();
        try {
            return pool.awaitTermination(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
