package ru.vkabz.civilizationSubscribe.manager;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ru.vkabz.civilizationSubscribe.CivilizationSubscribe;
import ru.vkabz.civilizationSubscribe.database.entity.Subscription;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Менеджер кэширования подписок.
 * Хранит данные о подписках в памяти для быстрого доступа без блокировки главного потока.
 */
public class SubscriptionCacheManager {
    private final CivilizationSubscribe plugin;
    private final Map<UUID, Subscription> cache = new ConcurrentHashMap<>();

    public SubscriptionCacheManager(@NotNull CivilizationSubscribe plugin) {
        this.plugin = plugin;
    }

    /**
     * Загружает подписку игрока асинхронно и кэширует её.
     *
     * @param playerUuid UUID игрока
     */
    public void loadSubscription(@NotNull UUID playerUuid) {
        String playerUuidStr = playerUuid.toString();
        long now = System.currentTimeMillis();

        plugin.getDatabase()
            .getSubscriptionsRepository()
            .findActive(playerUuidStr, now)
            .thenAccept(subscriptionOpt -> {
                if (subscriptionOpt.isPresent()) {
                    cache.put(playerUuid, subscriptionOpt.get());
                } else {
                    cache.remove(playerUuid);
                }
            })
            .exceptionally(ex -> {
                plugin.getLogger().warning("Ошибка загрузки подписки из БД для " + playerUuid + ": " + ex.getMessage());
                return null;
            });
    }

    /**
     * Получает подписку из кэша (синхронно, без блокировки).
     *
     * @param playerUuid UUID игрока
     * @return Optional с подпиской если есть
     */
    @Nullable
    public Subscription getCached(@NotNull UUID playerUuid) {
        return cache.get(playerUuid);
    }

    /**
     * Обновляет кэш с конкретной подпиской.
     *
     * @param playerUuid UUID игрока
     * @param subscription подписка для кэширования
     */
    public void updateCache(@NotNull UUID playerUuid, @NotNull Subscription subscription) {
        cache.put(playerUuid, subscription);
    }

    /**
     * Проверяет наличие активной подписки в кэше.
     *
     * @param playerUuid UUID игрока
     * @return true если подписка активна
     */
    public boolean hasActiveSubscription(@NotNull UUID playerUuid) {
        return cache.containsKey(playerUuid);
    }

    /**
     * Удаляет подписку из кэша.
     *
     * @param playerUuid UUID игрока
     */
    public void invalidate(@NotNull UUID playerUuid) {
        cache.remove(playerUuid);
    }

    /**
     * Очищает весь кэш.
     */
    public void clearAll() {
        cache.clear();
    }

    /**
     * Обновляет кэш для всех онлайн игроков.
     */
    public void refreshAllOnline() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            loadSubscription(player.getUniqueId());
        }
    }
}
