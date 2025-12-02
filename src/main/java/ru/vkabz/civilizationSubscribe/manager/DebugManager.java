package ru.vkabz.civilizationSubscribe.manager;

import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import ru.vkabz.civilizationSubscribe.CivilizationSubscribe;
import ru.vkabz.civilizationSubscribe.config.PluginConfig;

import java.util.logging.Level;

/**
 * Управляет выводом отладочной информации на основе флага debug в конфиге.
 */
@RequiredArgsConstructor
public class DebugManager {

    private final CivilizationSubscribe plugin;

    public boolean isDebugEnabled() {
        PluginConfig config = plugin.getConfigManager().getConfig();
        return config != null && config.debug();
    }

    public void debug(@NotNull String message) {
        if (isDebugEnabled()) {
            plugin.getLogger().info("[DEBUG] " + message);
        }
    }

    public void debug(@NotNull String format, Object... args) {
        if (isDebugEnabled()) {
            plugin.getLogger().info("[DEBUG] " + String.format(format, args));
        }
    }

    public void warn(@NotNull String message) {
        if (isDebugEnabled()) {
            plugin.getLogger().warning("[DEBUG] " + message);
        }
    }

    public void warn(@NotNull String format, Object... args) {
        if (isDebugEnabled()) {
            plugin.getLogger().warning("[DEBUG] " + String.format(format, args));
        }
    }

    public void severe(@NotNull String message) {
        if (isDebugEnabled()) {
            plugin.getLogger().severe("[DEBUG] " + message);
        }
    }

    public void severe(@NotNull String format, Object... args) {
        if (isDebugEnabled()) {
            plugin.getLogger().severe("[DEBUG] " + String.format(format, args));
        }
    }

    public void severe(@NotNull String message, @NotNull Throwable throwable) {
        if (isDebugEnabled()) {
            plugin.getLogger().log(Level.SEVERE, "[DEBUG] " + message, throwable);
        }
    }

    public void logExecutionTime(@NotNull String operation, long startTime) {
        if (isDebugEnabled()) {
            long duration = System.currentTimeMillis() - startTime;
            plugin.getLogger().info("[DEBUG] " + operation + " выполнено за " + duration + "ms");
        }
    }
}
