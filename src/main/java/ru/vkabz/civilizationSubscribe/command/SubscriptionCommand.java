package ru.vkabz.civilizationSubscribe.command;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ru.vkabz.civilizationSubscribe.CivilizationSubscribe;
import ru.vkabz.civilizationSubscribe.config.MessagesConfig;
import ru.vkabz.civilizationSubscribe.util.ColorUtil;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.logging.Level;
import java.util.stream.Collectors;

public class SubscriptionCommand implements CommandExecutor, TabCompleter {

    private final CivilizationSubscribe plugin;
    private static final DateTimeFormatter DATE_FORMAT =
        DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZoneId.systemDefault());

    public SubscriptionCommand(CivilizationSubscribe plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            sender.sendMessage(color("&eИспользование: /subadmin grant <игрок> <месяцы>"));
            return true;
        }

        String subCommand = args[0].toLowerCase();

        if (subCommand.equals("grant")) {
            handleGrantCommand(sender, args);
            return true;
        }

        sender.sendMessage(color("&cНеизвестная команда. Используйте: /subadmin grant <игрок> <месяцы>"));
        return true;
    }

    private void handleGrantCommand(CommandSender sender, String[] args) {
        MessagesConfig messages = plugin.getPluginConfig().messages();

        // Проверка прав
        if (!sender.hasPermission("civilizationsubscribe.admin")) {
            sender.sendMessage(color(messages.noPermission()));
            return;
        }

        // Проверка аргументов
        if (args.length < 3) {
            sender.sendMessage(color(messages.grantUsage()));
            return;
        }

        // Парсинг количества месяцев
        int parsedMonths;
        try {
            parsedMonths = Integer.parseInt(args[2]);
        } catch (NumberFormatException e) {
            parsedMonths = 0;
        }
        if (parsedMonths < 1 || parsedMonths > 12) {
            sender.sendMessage(color(messages.invalidMonths()));
            return;
        }
        int months = parsedMonths;

        // Поиск по нику офлайн-игрока может сходить в сеть, поэтому и он вне тика
        String requestedName = args[1];
        plugin.getDatabase().getAsync().supplyAsync(() -> findTarget(requestedName))
            .thenCompose(target -> {
                String playerName = target.getName() != null ? target.getName() : "Unknown";
                return plugin.getDatabase().getSubscriptionsRepository()
                    .grant(target.getUniqueId().toString(), playerName, months, System.currentTimeMillis())
                    .thenAccept(result -> {
                        // Синхронизируем игрока (обновляет кэш и группу)
                        plugin.getSyncManager().syncPlayer(target.getUniqueId());

                        String template = result.extended() ? messages.grantExtended() : messages.grantSuccess();
                        sender.sendMessage(color(template
                            .replace("{player}", playerName)
                            .replace("{months}", String.valueOf(months))
                            .replace("{expires}", DATE_FORMAT.format(result.expiresAt().toInstant()))));
                    });
            })
            .exceptionally(ex -> {
                plugin.getLogger().log(Level.SEVERE, "Ошибка при выдаче подписки " + requestedName, ex);
                sender.sendMessage(color(messages.grantError()));
                return null;
            });
    }

    private OfflinePlayer findTarget(String name) {
        OfflinePlayer online = Bukkit.getPlayerExact(name);
        return online != null ? online : Bukkit.getOfflinePlayer(name);
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (!sender.hasPermission("civilizationsubscribe.admin")) {
            return List.of();
        }

        if (args.length == 1) {
            return List.of("grant").stream()
                .filter(s -> s.startsWith(args[0].toLowerCase()))
                .collect(Collectors.toList());
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("grant")) {
            return Bukkit.getOnlinePlayers().stream()
                .map(p -> p.getName())
                .filter(name -> name.toLowerCase().startsWith(args[1].toLowerCase()))
                .collect(Collectors.toList());
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("grant")) {
            return List.of("1", "2", "3", "6", "12");
        }

        return List.of();
    }

    private String color(String message) {
        return ColorUtil.colorizeToString(plugin.getConfigManager().getConfig().messages().prefix() + " " + message);
    }
}
