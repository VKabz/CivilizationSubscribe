package ru.vkabz.civilizationSubscribe.manager;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.Node;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.jetbrains.annotations.NotNull;
import ru.vkabz.civilizationSubscribe.CivilizationSubscribe;
import ru.vkabz.civilizationSubscribe.config.SyncConfig;
import ru.vkabz.civilizationSubscribe.database.entity.Subscription;

import java.util.Optional;
import java.util.UUID;

/**
 * Менеджер синхронизации подписок с группами LuckPerms.
 * Все операции выполняются асинхронно.
 */
public class SubscriptionSyncManager implements Listener {
    private final CivilizationSubscribe plugin;
    private final LuckPerms luckPerms;
    private final SyncConfig config;
    private BukkitRunnable autoSyncTask;

    public SubscriptionSyncManager(@NotNull CivilizationSubscribe plugin, @NotNull LuckPerms luckPerms) {
        this.plugin = plugin;
        this.luckPerms = luckPerms;
        this.config = plugin.getPluginConfig().sync();
    }

    /**
     * Синхронизирует подписку игрока с группой LuckPerms.
     * Обновляет кэш и группу. Выполняется асинхронно.
     *
     * @param playerUuid UUID игрока
     */
    public void syncPlayer(@NotNull UUID playerUuid) {
        String playerUuidStr = playerUuid.toString();
        long now = System.currentTimeMillis();

        // Асинхронно получаем подписку и обновляем кэш + группу
        plugin.getDatabase()
            .getSubscriptionsRepository()
            .findActive(playerUuidStr, now)
            .thenAccept(subscriptionOpt -> {
                // Обновляем кэш
                if (subscriptionOpt.isPresent()) {
                    plugin.getCacheManager().updateCache(playerUuid, subscriptionOpt.get());
                } else {
                    plugin.getCacheManager().invalidate(playerUuid);
                }

                // Обновляем группу
                updatePlayerGroup(playerUuid, subscriptionOpt.isPresent());
            })
            .exceptionally(ex -> {
                plugin.getLogger().warning("Ошибка синхронизации подписки игрока " + playerUuid + ": " + ex.getMessage());
                return null;
            });
    }

    /**
     * Запускает автоматическую синхронизацию если включена в конфиге
     */
    public void startAutoSync() {
        if (!config.autoSyncEnabled()) {
            return;
        }

        long intervalTicks = config.autoSyncInterval() * 20L; // конвертируем секунды в тики

        autoSyncTask = new BukkitRunnable() {
            @Override
            public void run() {
                syncAllOnlinePlayers();
            }
        };

        autoSyncTask.runTaskTimerAsynchronously(plugin, intervalTicks, intervalTicks);
    }

    /**
     * Останавливает автоматическую синхронизацию
     */
    public void stopAutoSync() {
        if (autoSyncTask != null && !autoSyncTask.isCancelled()) {
            autoSyncTask.cancel();
        }
    }

    /**
     * Синхронизирует всех онлайн игроков
     */
    private void syncAllOnlinePlayers() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            syncPlayer(player.getUniqueId());
        }
    }

    /**
     * Обработчик входа игрока на сервер
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        UUID playerUuid = event.getPlayer().getUniqueId();

        if (!config.syncOnJoin()) {
            // Если синхронизация отключена, только загружаем кэш
            plugin.getCacheManager().loadSubscription(playerUuid);
            return;
        }

        // Небольшая задержка перед синхронизацией (обновит и кэш, и группу)
        Bukkit.getScheduler().runTaskLaterAsynchronously(plugin, () -> {
            syncPlayer(playerUuid);
        }, 20L);
    }

    /**
     * Обновляет группу игрока в LuckPerms.
     * Добавляет группу если подписка активна, удаляет если нет.
     *
     * @param playerUuid UUID игрока
     * @param hasActiveSubscription есть ли активная подписка
     */
    private void updatePlayerGroup(@NotNull UUID playerUuid, boolean hasActiveSubscription) {
        String groupName = config.subscriptionGroup();

        // Загружаем пользователя LuckPerms асинхронно
        luckPerms.getUserManager().loadUser(playerUuid).thenAccept(user -> {
            if (user == null) {
                plugin.getLogger().warning("Не удалось загрузить пользователя LuckPerms: " + playerUuid);
                return;
            }

            boolean hasGroup = user.getNodes().stream()
                .anyMatch(node -> node.getKey().equals("group." + groupName));

            if (hasActiveSubscription && !hasGroup) {
                // Добавляем группу
                Node groupNode = Node.builder("group." + groupName).build();
                user.data().add(groupNode);
                luckPerms.getUserManager().saveUser(user);
            } else if (!hasActiveSubscription && hasGroup) {
                // Удаляем группу
                Node groupNode = Node.builder("group." + groupName).build();
                user.data().remove(groupNode);
                luckPerms.getUserManager().saveUser(user);
            }
        }).exceptionally(ex -> {
            plugin.getLogger().warning("Ошибка обновления группы для игрока " + playerUuid + ": " + ex.getMessage());
            return null;
        });
    }
}
