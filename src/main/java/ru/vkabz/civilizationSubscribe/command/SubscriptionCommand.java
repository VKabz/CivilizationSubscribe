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
import ru.vkabz.civilizationSubscribe.database.entity.Subscription;
import ru.vkabz.civilizationSubscribe.util.ColorUtil;

import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

public class SubscriptionCommand implements CommandExecutor, TabCompleter {

    private final CivilizationSubscribe plugin;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM.yyyy HH:mm");

    public SubscriptionCommand(CivilizationSubscribe plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            sender.sendMessage(color("<#FFD24A>◆</#FFD24A> <#FFEDB8>Использование: <click:run_command:'/subadmin'><hover:show_text:'<#FFEDB8>Нажмите, чтобы открыть'><#70D6FF><u>/subadmin</u></#70D6FF></hover></click> grant <игрок> <месяцы>"));
            return true;
        }

        String subCommand = args[0].toLowerCase();

        if (subCommand.equals("grant")) {
            handleGrantCommand(sender, args);
            return true;
        }

        sender.sendMessage(color("<#FF6B6B>✖</#FF6B6B> <#FFD3CC>Неизвестная команда. Используйте: <click:run_command:'/subadmin'><hover:show_text:'<#FFEDB8>Нажмите, чтобы открыть'><#70D6FF><u>/subadmin</u></#70D6FF></hover></click> grant <игрок> <месяцы>"));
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

        // Не дёргаем hasPlayedBefore() — он синхронно грузит NBT с диска (фриз main треда
        // 100-2000мс на серверах с 15k+ playerdata). Если онлайн — берём напрямую,
        // иначе доверяем admin что ник верный (Bukkit.getOfflinePlayer не блокирует, только обёртку создаёт).
        org.bukkit.entity.Player online = Bukkit.getPlayerExact(args[1]);
        OfflinePlayer target = online != null ? online : Bukkit.getOfflinePlayer(args[1]);

        // Парсинг количества месяцев
        int months;
        try {
            months = Integer.parseInt(args[2]);
            if (months < 1 || months > 12) {
                sender.sendMessage(color(messages.invalidMonths()));
                return;
            }
        } catch (NumberFormatException e) {
            sender.sendMessage(color(messages.invalidMonths()));
            return;
        }

        String playerUuid = target.getUniqueId().toString();
        String playerName = target.getName() != null ? target.getName() : "Unknown";
        long now = System.currentTimeMillis();

        // Ищем существующую подписку
        plugin.getDatabase().getSubscriptionsRepository().findByUserUuid(playerUuid)
            .thenAccept(existingSubOpt -> {
                Calendar cal = Calendar.getInstance();
                cal.setTimeInMillis(now);

                if (existingSubOpt.isPresent()) {
                    // Продлеваем существующую подписку
                    Subscription existing = existingSubOpt.get();
                    Timestamp currentExpiresAt = existing.getExpiresAt();

                    // Если дата окончания в будущем, добавляем к ней, иначе к текущему времени
                    if (currentExpiresAt != null && currentExpiresAt.getTime() > now) {
                        cal.setTimeInMillis(currentExpiresAt.getTime());
                    }

                    cal.add(Calendar.MONTH, months);
                    Timestamp newExpiresAt = new Timestamp(cal.getTimeInMillis());

                    plugin.getDatabase().getSubscriptionsRepository()
                        .updateExpiresAt(existing.getId(), newExpiresAt)
                        .thenAccept(success -> {
                            if (success) {
                                // Синхронизируем игрока (обновляет кэш и группу)
                                plugin.getSyncManager().syncPlayer(target.getUniqueId());

                                sender.sendMessage(color(messages.grantExtended()
                                    .replace("{player}", playerName)
                                    .replace("{months}", String.valueOf(months))
                                    .replace("{expires}", dateFormat.format(newExpiresAt))));
                            } else {
                                sender.sendMessage(color(messages.grantError()));
                            }
                        });
                } else {
                    // Создаем новую подписку
                    cal.add(Calendar.MONTH, months);
                    Timestamp expiresAt = new Timestamp(cal.getTimeInMillis());

                    plugin.getDatabase().getSubscriptionsRepository()
                        .createManualSubscription(playerUuid, playerName, expiresAt)
                        .thenAccept(success -> {
                            if (success) {
                                // Синхронизируем игрока (обновляет кэш и группу)
                                plugin.getSyncManager().syncPlayer(target.getUniqueId());

                                sender.sendMessage(color(messages.grantSuccess()
                                    .replace("{player}", playerName)
                                    .replace("{months}", String.valueOf(months))
                                    .replace("{expires}", dateFormat.format(expiresAt))));
                            } else {
                                sender.sendMessage(color(messages.grantError()));
                            }
                        });
                }
            })
            .exceptionally(ex -> {
                plugin.getLogger().severe("Ошибка при поиске подписки: " + ex.getMessage());
                sender.sendMessage(color(messages.grantError()));
                return null;
            });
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
        return ColorUtil.colorizeToString(message);
    }
}
