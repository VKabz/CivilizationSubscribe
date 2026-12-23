package ru.vkabz.civilizationSubscribe;

import lombok.Getter;
import net.luckperms.api.LuckPerms;
import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import ru.vkabz.civilizationSubscribe.command.SubscriptionCommand;
import ru.vkabz.civilizationSubscribe.command.SubscriptionRewardCommand;
import ru.vkabz.civilizationSubscribe.config.PluginConfig;
import ru.vkabz.civilizationSubscribe.database.Database;
import ru.vkabz.civilizationSubscribe.listener.SlotReservationListener;
import ru.vkabz.civilizationSubscribe.manager.ConfigManager;
import ru.vkabz.civilizationSubscribe.manager.DebugManager;
import ru.vkabz.civilizationSubscribe.manager.PendingRewards;
import ru.vkabz.civilizationSubscribe.manager.SubscriptionCacheManager;
import ru.vkabz.civilizationSubscribe.manager.SubscriptionSyncManager;
import ru.vkabz.civilizationSubscribe.placeholder.SubscriptionPlaceholders;
import ru.vkabz.civilizationSubscribe.util.Sched;

import java.util.logging.Level;

public final class CivilizationSubscribe extends JavaPlugin {

    @Getter
    private ConfigManager configManager;
    @Getter
    private Database database;
    @Getter
    private DebugManager debugManager;
    @Getter
    private LuckPerms luckPerms;
    @Getter
    private SubscriptionCacheManager cacheManager;
    @Getter
    private SubscriptionSyncManager syncManager;
    @Getter
    private final PendingRewards pendingRewards = new PendingRewards();

    @Override
    public void onEnable() {
        // Проверка и инициализация LuckPerms
        if (!setupLuckPerms()) {
            getLogger().severe("LuckPerms не найден! Плагин не может работать без LuckPerms.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        try {
            this.configManager = new ConfigManager(this);
            this.configManager.load();
            this.debugManager = new DebugManager(this);
        } catch (Exception e) {
            getLogger().log(Level.SEVERE, "Не удалось загрузить конфигурацию", e);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        try {
            this.database = new Database(this, configManager.getConfig().database());
            this.database.connect();
            this.cacheManager = new SubscriptionCacheManager(this);
        } catch (Exception e) {
            getLogger().log(Level.SEVERE, "Не удалось подключиться к базе", e);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        SubscriptionCommand subCommand = new SubscriptionCommand(this);
        if (getCommand("subadmin") != null) {
            getCommand("subadmin").setExecutor(subCommand);
            getCommand("subadmin").setTabCompleter(subCommand);
        }

        SubscriptionRewardCommand rewardCommand = new SubscriptionRewardCommand(this);
        if (getCommand("subreward") != null) {
            getCommand("subreward").setExecutor(rewardCommand);
        }

        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new SubscriptionPlaceholders(this).register();
            getLogger().info("PlaceholderAPI интеграция включена");
        } else {
            getLogger().warning("PlaceholderAPI не найден - плейсхолдеры не будут работать");
        }

        this.syncManager = new SubscriptionSyncManager(this, luckPerms);
        getServer().getPluginManager().registerEvents(syncManager, this);
        syncManager.startAutoSync();
        getLogger().info("Синхронизация подписок с LuckPerms включена");

        if (configManager.getConfig().slots().enabled()) {
            getServer().getPluginManager().registerEvents(new SlotReservationListener(this), this);
            getLogger().info("Резервирование слотов для подписчиков включено (макс. обычных: "
                + configManager.getConfig().slots().maxRegularSlots() + ")");
        }

        getLogger().info("CivilizationSubscribe включен");
    }

    private boolean setupLuckPerms() {
        RegisteredServiceProvider<LuckPerms> provider = Bukkit.getServicesManager().getRegistration(LuckPerms.class);
        if (provider != null) {
            luckPerms = provider.getProvider();
            return true;
        }
        return false;
    }

    public PluginConfig getPluginConfig() {
        return configManager.getConfig();
    }

    /** Награды, отмеченные в БД, но не выданные до выключения: игрок сможет забрать их снова. */
    private void revertUndelivered() {
        for (Runnable revert : pendingRewards.drain()) {
            try {
                revert.run();
            } catch (RuntimeException e) {
                getLogger().log(Level.SEVERE, "Не удалось вернуть невыданную награду", e);
            }
        }
    }

    @Override
    public void onDisable() {
        if (syncManager != null) {
            syncManager.stopAutoSync();
        }
        Sched.cancelAll(this);
        if (database != null) {
            if (!database.getAsync().close()) {
                getLogger().warning("Не все операции с БД завершились за 10 секунд");
            }
            revertUndelivered();
            database.disconnect();
        }
        getLogger().info("CivilizationSubscribe отключен");
    }
}
