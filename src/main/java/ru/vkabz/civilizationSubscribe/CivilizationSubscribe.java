package ru.vkabz.civilizationSubscribe;

import lombok.Getter;
import org.bukkit.plugin.java.JavaPlugin;
import ru.vkabz.civilizationSubscribe.command.SubscriptionCommand;
import ru.vkabz.civilizationSubscribe.database.Database;
import ru.vkabz.civilizationSubscribe.manager.ConfigManager;
import ru.vkabz.civilizationSubscribe.manager.DebugManager;

import java.util.logging.Level;

public final class CivilizationSubscribe extends JavaPlugin {

    @Getter
    private ConfigManager configManager;
    @Getter
    private Database database;
    @Getter
    private DebugManager debugManager;

    @Override
    public void onEnable() {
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
        } catch (Exception e) {
            getLogger().log(Level.SEVERE, "Не удалось подключиться к базе", e);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        SubscriptionCommand subCommand = new SubscriptionCommand(this);
        if (getCommand("sub") != null) {
            getCommand("sub").setExecutor(subCommand);
            getCommand("sub").setTabCompleter(subCommand);
        }

        getLogger().info("CivilizationSubscribe включен");
    }

    @Override
    public void onDisable() {
        if (database != null) {
            database.disconnect();
        }
        getLogger().info("CivilizationSubscribe отключен");
    }
}
