package ru.vkabz.civilizationSubscribe.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ru.vkabz.civilizationSubscribe.CivilizationSubscribe;
import ru.vkabz.civilizationSubscribe.util.ColorUtil;

import java.util.*;

public class SubscriptionCommand implements CommandExecutor, TabCompleter {

    private final CivilizationSubscribe plugin;

    public SubscriptionCommand(CivilizationSubscribe plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        sender.sendMessage(color("&eПодписки пока в разработке."));
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        return List.of();
    }

    private String color(String message) {
        return ColorUtil.colorizeToString(plugin.getConfigManager().getConfig().messages().prefix() + " " + message);
    }
}
