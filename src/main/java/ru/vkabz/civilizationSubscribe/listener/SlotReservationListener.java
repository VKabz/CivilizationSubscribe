package ru.vkabz.civilizationSubscribe.listener;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.model.user.User;
import net.luckperms.api.query.QueryOptions;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.jetbrains.annotations.NotNull;
import ru.vkabz.civilizationSubscribe.CivilizationSubscribe;
import ru.vkabz.civilizationSubscribe.config.SlotsConfig;
import ru.vkabz.civilizationSubscribe.database.entity.Subscription;
import ru.vkabz.civilizationSubscribe.util.ColorUtil;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Резервирование слотов для подписчиков.
 *
 * Логика:
 *  - всего обычных слотов = max-regular-slots (по умолчанию 100);
 *  - обычные слоты считаются как онлайн-игроки БЕЗ активной подписки;
 *  - подписчики не учитываются в этом счётчике и заходят всегда (пока сервер физически принимает);
 *  - если обычные слоты заполнены — игрок без подписки получает kick-сообщение.
 */
public class SlotReservationListener implements Listener {

    private final CivilizationSubscribe plugin;

    public SlotReservationListener(@NotNull CivilizationSubscribe plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        SlotsConfig cfg = plugin.getPluginConfig().slots();
        if (!cfg.enabled()) {
            return;
        }

        UUID joining = event.getUniqueId();
        String subGroup = plugin.getPluginConfig().sync().subscriptionGroup();

        // Одна загрузка LuckPerms-юзера на проверку bypass + группы подписки
        User lpUser = loadLuckPermsUser(joining);
        if (lpUser != null) {
            QueryOptions opts = plugin.getLuckPerms().getContextManager().getStaticQueryOptions();
            if (!cfg.bypassPermission().isEmpty()
                && lpUser.getCachedData().getPermissionData(opts)
                    .checkPermission(cfg.bypassPermission()).asBoolean()) {
                return;
            }
            if (lpUser.getCachedData().getPermissionData(opts)
                .checkPermission("group." + subGroup).asBoolean()) {
                return;
            }
        }

        // Резервный путь — кэш/БД (на случай если LP ещё не догнала актуальное состояние)
        if (isSubscriber(joining)) {
            return;
        }

        int maxRegular = cfg.maxRegularSlots();
        int nonSubOnline = countNonSubscriberOnline(joining);

        if (nonSubOnline < maxRegular) {
            return;
        }

        String raw = plugin.getPluginConfig().messages().serverFullKick()
            .replace("\\n", "\n")
            .replace("{online}", String.valueOf(nonSubOnline))
            .replace("{max}", String.valueOf(maxRegular));
        String kickLegacy = ColorUtil.colorizeToString(raw);

        event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_FULL, kickLegacy);

        if (plugin.getDebugManager() != null) {
            plugin.getDebugManager().debug("Slots full: " + event.getName()
                + " (uuid=" + joining + ") nonSubOnline=" + nonSubOnline + "/" + maxRegular);
        }
    }

    /**
     * Загружает пользователя LuckPerms (Player.hasPermission не работает в AsyncPlayerPreLogin).
     */
    private User loadLuckPermsUser(@NotNull UUID uuid) {
        try {
            LuckPerms lp = plugin.getLuckPerms();
            return lp.getUserManager().loadUser(uuid).get(3, TimeUnit.SECONDS);
        } catch (Exception ex) {
            plugin.getLogger().warning("Не удалось загрузить LuckPerms-юзера " + uuid + ": " + ex.getMessage());
            return null;
        }
    }

    /**
     * Проверка подписки заходящего игрока. Запрос к БД блокирующий —
     * AsyncPlayerPreLoginEvent выполняется на async-потоке, это допустимо.
     */
    private boolean isSubscriber(@NotNull UUID uuid) {
        Subscription cached = plugin.getCacheManager().getCached(uuid);
        if (cached != null) {
            return true;
        }
        try {
            Optional<Subscription> sub = plugin.getDatabase()
                .getSubscriptionsRepository()
                .findActive(uuid.toString(), System.currentTimeMillis())
                .get(5, TimeUnit.SECONDS);
            if (sub.isPresent()) {
                plugin.getCacheManager().updateCache(uuid, sub.get());
                return true;
            }
        } catch (Exception ex) {
            plugin.getLogger().warning("Не удалось проверить подписку для " + uuid
                + " при входе: " + ex.getMessage());
        }
        return false;
    }

    /**
     * Считает онлайн-игроков без активной подписки.
     * Игрока, который сейчас входит, не учитываем (его UUID может быть в Bukkit.getOnlinePlayers
     * только после PlayerJoinEvent, но на всякий случай исключаем).
     */
    private int countNonSubscriberOnline(@NotNull UUID joining) {
        String bypassPerm = plugin.getPluginConfig().slots().bypassPermission();
        String subGroupPerm = "group." + plugin.getPluginConfig().sync().subscriptionGroup();
        int count = 0;
        for (Player p : Bukkit.getOnlinePlayers()) {
            UUID id = p.getUniqueId();
            if (id.equals(joining)) continue;
            if (!bypassPerm.isEmpty() && p.hasPermission(bypassPerm)) continue;
            if (p.hasPermission(subGroupPerm)) continue;
            if (plugin.getCacheManager().hasActiveSubscription(id)) continue;
            count++;
        }
        return count;
    }
}
