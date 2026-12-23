package ru.vkabz.civilizationSubscribe.command;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandException;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import ru.vkabz.civilizationSubscribe.CivilizationSubscribe;
import ru.vkabz.civilizationSubscribe.config.MessagesConfig;
import ru.vkabz.civilizationSubscribe.config.SubscriptionConfig;
import ru.vkabz.civilizationSubscribe.database.entity.Subscription;
import ru.vkabz.civilizationSubscribe.util.ColorUtil;
import ru.vkabz.civilizationSubscribe.util.Sched;
import ru.vkabz.civilizationSubscribe.util.SubscriptionRewardUtil;

import java.sql.Timestamp;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

public class SubscriptionRewardCommand implements CommandExecutor {

    private final CivilizationSubscribe plugin;

    public SubscriptionRewardCommand(@NotNull CivilizationSubscribe plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        MessagesConfig messages = plugin.getPluginConfig().messages();
        SubscriptionConfig subscriptionConfig = plugin.getPluginConfig().subscription();

        if (!(sender instanceof Player player)) {
            sendSync(sender, messages.playerOnly());
            return true;
        }

        if (!subscriptionConfig.rewardEnabled()) {
            plugin.getLogger().info("[subreward] Награды отключены в конфиге. player=" + player.getUniqueId());
            sendSync(player, messages.rewardDisabled());
            return true;
        }

        List<String> payoutCommands = subscriptionConfig.rewardDispatchCommands();
        if (payoutCommands == null || payoutCommands.isEmpty()) {
            plugin.getLogger().warning("[subreward] reward-dispatch-commands пустой. player=" + player.getUniqueId());
            sendSync(player, messages.rewardCommandError());
            return true;
        }

        long now = System.currentTimeMillis();
        String playerUuid = player.getUniqueId().toString();

        plugin.getDatabase().getSubscriptionsRepository()
            .findActive(playerUuid, now)
            .thenAccept(subscriptionOpt -> {
                if (subscriptionOpt.isEmpty()) {
                    plugin.getLogger().info("[subreward] Активная подписка не найдена. player=" + playerUuid);
                    sendSync(player, messages.rewardNoSubscription());
                    return;
                }

                Subscription subscription = subscriptionOpt.get();
                int cooldownDays = Math.max(1, subscriptionConfig.rewardCooldownDays());

                Long daysLeft = calculateDaysLeft(subscription.getLastRewardClaimAt(), now, cooldownDays);
                if (daysLeft != null && daysLeft > 0) {
                    plugin.getLogger().info("[subreward] Кулдаун активен. player=" + playerUuid
                        + ", daysLeft=" + daysLeft
                        + ", lastRewardClaimAt=" + subscription.getLastRewardClaimAt());
                    sendSync(player, messages.rewardCooldown().replace("{days_left}", String.valueOf(daysLeft)));
                    return;
                }

                long continuousDays = SubscriptionRewardUtil.continuousDays(subscription, now);
                double rewardAmount = SubscriptionRewardUtil.calculateRewardAmount(
                    subscriptionConfig,
                    continuousDays,
                    msg -> plugin.getLogger().warning(msg)
                );
                if (rewardAmount <= 0.0D) {
                    plugin.getLogger().warning("[subreward] Нулевая/отрицательная награда. player=" + playerUuid
                        + ", continuousDays=" + continuousDays
                        + ", baseAmount=" + subscriptionConfig.rewardBaseAmount()
                        + ", maxAmount=" + subscriptionConfig.rewardMaxAmount()
                        + ", tiers=" + subscriptionConfig.rewardTiers());
                    sendSync(player, messages.rewardCommandError());
                    return;
                }

                Timestamp claimAt = new Timestamp(now);
                Timestamp previousClaimAt = subscription.getLastRewardClaimAt();
                Runnable revert = () -> plugin.getDatabase().getSubscriptionsRepository()
                    .revertRewardClaim(subscription.getId(), previousClaimAt);
                plugin.getDatabase().getSubscriptionsRepository()
                    .tryMarkRewardClaimed(subscription.getId(), claimAt, cooldownDays,
                        () -> plugin.getPendingRewards().put(subscription.getId(), revert))
                    .thenAccept(updated -> {
                        if (!updated) {
                            Long retryDaysLeft = calculateDaysLeft(subscription.getLastRewardClaimAt(), System.currentTimeMillis(), cooldownDays);
                            long safeDaysLeft = retryDaysLeft == null ? cooldownDays : Math.max(1L, retryDaysLeft);
                            plugin.getLogger().warning("[subreward] Не удалось отметить выдачу (tryMarkRewardClaimed=false). player="
                                + playerUuid
                                + ", subscriptionId=" + subscription.getId()
                                + ", cooldownDays=" + cooldownDays
                                + ", fallbackDaysLeft=" + safeDaysLeft);
                            sendSync(player, messages.rewardCooldown().replace("{days_left}", String.valueOf(safeDaysLeft)));
                            return;
                        }

                        subscription.setLastRewardClaimAt(claimAt);
                        plugin.getCacheManager().updateCache(player.getUniqueId(), subscription);

                        dispatchRewardCommands(player, subscription.getId(), rewardAmount, continuousDays);
                    })
                    .exceptionally(ex -> {
                        plugin.getLogger().log(
                            Level.WARNING,
                            "[subreward] Ошибка фиксации награды. player=" + playerUuid
                                + ", subscriptionId=" + subscription.getId()
                                + ", cooldownDays=" + cooldownDays,
                            unwrap(ex)
                        );
                        sendSync(player, messages.rewardCommandError());
                        return null;
                    });
            })
            .exceptionally(ex -> {
                plugin.getLogger().log(
                    Level.WARNING,
                    "[subreward] Ошибка чтения подписки для выдачи награды. player=" + playerUuid,
                    unwrap(ex)
                );
                sendSync(player, messages.rewardCommandError());
                return null;
            });

        return true;
    }

    /**
     * Команды от консоли — в глобальном регионе (на Leaf это основной поток).
     * Отметка снимается, только если ни одна команда не нашлась, то есть ничего не выдано.
     */
    private void dispatchRewardCommands(@NotNull Player player, @NotNull String subscriptionId, double amount, long continuousDays) {
        String amountString = SubscriptionRewardUtil.formatAmount(amount);
        String uuid = player.getUniqueId().toString();
        MessagesConfig messages = plugin.getPluginConfig().messages();

        Sched.global(plugin, () -> {
            Runnable revert = plugin.getPendingRewards().take(subscriptionId);
            if (revert == null) {
                return;
            }

            boolean executed = false;
            for (String template : plugin.getPluginConfig().subscription().rewardDispatchCommands()) {
                if (template == null || template.isBlank()) {
                    continue;
                }

                String command = template
                    .replace("{player}", player.getName())
                    .replace("{uuid}", uuid)
                    .replace("{amount}", amountString)
                    .replace("{days}", String.valueOf(continuousDays));

                if (command.startsWith("/")) {
                    command = command.substring(1);
                }

                try {
                    if (Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command)) {
                        executed = true;
                    } else {
                        plugin.getLogger().warning("[subreward] Команда выдачи вернула false: " + command);
                    }
                } catch (CommandException e) {
                    // Команда могла успеть начислить, поэтому считаем её выполненной
                    executed = true;
                    plugin.getLogger().log(Level.SEVERE, "[subreward] Ошибка команды выдачи: " + command, e);
                }
            }

            if (!executed) {
                revertClaim(player, revert);
                player.sendMessage(color(messages.rewardCommandError()));
                return;
            }

            plugin.getLogger().info("[subreward] Награда выдана. player=" + uuid
                + ", subscriptionId=" + subscriptionId
                + ", amount=" + amountString
                + ", continuousDays=" + continuousDays);
            player.sendMessage(color(messages.rewardSuccess()
                .replace("{amount}", amountString)
                .replace("{days}", String.valueOf(continuousDays))));
        });
    }

    private void revertClaim(@NotNull Player player, @NotNull Runnable revert) {
        plugin.getDatabase().getAsync().runAsync(revert)
            .thenRun(() -> plugin.getSyncManager().syncPlayer(player.getUniqueId()))
            .exceptionally(ex -> {
                plugin.getLogger().log(Level.SEVERE, "[subreward] Не удалось вернуть награду. player=" + player.getUniqueId(), ex);
                return null;
            });
    }

    private Long calculateDaysLeft(Timestamp lastClaimAt, long nowMillis, int cooldownDays) {
        if (lastClaimAt == null) {
            return null;
        }

        long nextClaimMillis = lastClaimAt.getTime() + TimeUnit.DAYS.toMillis(cooldownDays);
        if (nextClaimMillis <= nowMillis) {
            return 0L;
        }

        double daysLeft = (nextClaimMillis - nowMillis) / (double) TimeUnit.DAYS.toMillis(1);
        return Math.max(1L, (long) Math.ceil(daysLeft));
    }

    private void sendSync(@NotNull CommandSender sender, @NotNull String message) {
        Sched.global(plugin, () ->
            sender.sendMessage(color(message))
        );
    }

    private String color(@NotNull String message) {
        return ColorUtil.colorizeToString(plugin.getPluginConfig().messages().prefix() + " " + message);
    }

    private Throwable unwrap(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        return current;
    }
}
