package ru.vkabz.civilizationSubscribe.async;

import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

/**
 * Выполняет задачи в асинхронном потоке через Bukkit scheduler.
 */
public class AsyncExecutor implements Executor {
    private final JavaPlugin plugin;

    public AsyncExecutor(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(Runnable command) {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, command);
    }

    public <T> CompletableFuture<T> supplyAsync(Supplier<T> supplier) {
        return CompletableFuture.supplyAsync(supplier, this);
    }

    public CompletableFuture<Void> runAsync(Runnable runnable) {
        return CompletableFuture.runAsync(runnable, this);
    }
}
