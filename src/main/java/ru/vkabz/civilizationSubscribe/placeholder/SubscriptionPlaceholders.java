package ru.vkabz.civilizationSubscribe.placeholder;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ru.vkabz.civilizationSubscribe.CivilizationSubscribe;
import ru.vkabz.civilizationSubscribe.config.PlaceholdersConfig;
import ru.vkabz.civilizationSubscribe.database.entity.Subscription;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Optional;

/**
 * PlaceholderAPI интеграция для отображения информации о подписках игроков.
 *
 * Поддерживаемые плейсхолдеры:
 * - %civilizationsubscribe_badge% - значок (звездочка для активных подписок)
 * - %civilizationsubscribe_status% - статус подписки (Активна/Отсутствует)
 * - %civilizationsubscribe_expires% - дата окончания подписки или "__"
 */
public class SubscriptionPlaceholders extends PlaceholderExpansion {
    private final CivilizationSubscribe plugin;
    private final PlaceholdersConfig config;

    public SubscriptionPlaceholders(@NotNull CivilizationSubscribe plugin) {
        this.plugin = plugin;
        this.config = plugin.getPluginConfig().placeholders();
    }

    @Override
    public @NotNull String getIdentifier() {
        return "civilizationsubscribe";
    }

    @Override
    public @NotNull String getAuthor() {
        return plugin.getDescription().getAuthors().toString();
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) {
            return null;
        }

        String playerUuid = player.getUniqueId().toString();
        long now = System.currentTimeMillis();

        // Синхронно получаем активную подписку
        Optional<Subscription> activeSub = getActiveSubscription(playerUuid, now);

        return switch (params.toLowerCase()) {
            case "badge" -> activeSub.isPresent()
                ? config.badgeActive()
                : config.badgeInactive();

            case "status" -> activeSub.isPresent()
                ? config.statusActive()
                : config.statusInactive();

            case "expires" -> activeSub.map(sub -> formatDate(sub.getNextChargeAt()))
                .orElse(config.noSubscriptionPlaceholder());

            default -> null;
        };
    }

    /**
     * Синхронно получает активную подписку игрока
     */
    private Optional<Subscription> getActiveSubscription(String playerUuid, long now) {
        try {
            return plugin.getDatabase()
                .getSubscriptionsRepository()
                .findActive(playerUuid, now)
                .get(); // Синхронное ожидание
        } catch (Exception e) {
            plugin.getLogger().warning("Ошибка при получении подписки для плейсхолдера: " + e.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Форматирует timestamp в читаемую дату
     */
    private String formatDate(java.sql.Timestamp timestamp) {
        try {
            if (timestamp == null) {
                return config.noSubscriptionPlaceholder();
            }
            SimpleDateFormat sdf = new SimpleDateFormat(config.dateFormat());
            return sdf.format(new Date(timestamp.getTime()));
        } catch (Exception e) {
            plugin.getLogger().warning("Ошибка форматирования даты: " + e.getMessage());
            return config.noSubscriptionPlaceholder();
        }
    }
}
