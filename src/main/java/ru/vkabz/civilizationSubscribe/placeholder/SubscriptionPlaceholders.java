package ru.vkabz.civilizationSubscribe.placeholder;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ru.vkabz.civilizationSubscribe.CivilizationSubscribe;
import ru.vkabz.civilizationSubscribe.config.PlaceholdersConfig;
import ru.vkabz.civilizationSubscribe.config.SubscriptionConfig;
import ru.vkabz.civilizationSubscribe.database.entity.Subscription;
import ru.vkabz.civilizationSubscribe.util.SubscriptionRewardUtil;

import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.TimeUnit;

/**
 * PlaceholderAPI интеграция для отображения информации о подписках игроков.
 *
 * Использует кэш для мгновенного доступа без блокировки главного потока.
 *
 * Поддерживаемые плейсхолдеры:
 * - %civilizationsubscribe_badge% - значок (звездочка для активных подписок)
 * - %civilizationsubscribe_status% - статус подписки (Активна/Отсутствует)
 * - %civilizationsubscribe_expires% - дата окончания оплаченного периода или "__"
 * - %civilizationsubscribe_continuous_days% - дни непрерывной активной подписки
 * - %civilizationsubscribe_reward_now% - награда, если забрать сейчас
 * - %civilizationsubscribe_reward_tomorrow% - прогноз награды на завтра
 * - %civilizationsubscribe_reward_in_15_days% - прогноз награды через N дней (из конфига)
 * - %civilizationsubscribe_reward_timeout% - оставшийся таймаут в днях или "отсутствует"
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

        // Читаем из кэша - мгновенно, без блокировки главного потока!
        Subscription subscription = plugin.getCacheManager().getCached(player.getUniqueId());

        return switch (params.toLowerCase()) {
            case "badge" -> subscription != null
                ? config.badgeActive()
                : config.badgeInactive();

            case "status" -> subscription != null
                ? config.statusActive()
                : config.statusInactive();

            case "expires" -> subscription != null
                ? formatDate(subscription.getExpiresAt())
                : config.noSubscriptionPlaceholder();

            case "continuous_days" -> subscription != null
                ? String.valueOf(SubscriptionRewardUtil.continuousDays(subscription, System.currentTimeMillis()))
                : config.noSubscriptionPlaceholder();

            case "reward_now", "reward_claim_now" -> formatRewardAmount(subscription, 0);

            case "reward_tomorrow" -> formatRewardAmount(subscription, Math.max(0, config.rewardTomorrowOffsetDays()));

            case "reward_in_15_days", "reward_in_days" -> formatRewardAmount(subscription, Math.max(0, config.rewardInDaysOffset()));

            case "reward_timeout", "reward_cooldown" -> formatRewardTimeout(subscription);

            default -> null;
        };
    }

    @NotNull
    private String formatRewardAmount(@Nullable Subscription subscription, int offsetDays) {
        if (subscription == null) {
            return config.noSubscriptionPlaceholder();
        }

        long now = System.currentTimeMillis();
        long days = SubscriptionRewardUtil.continuousDaysWithOffset(
            subscription.getContinuousActiveSince(),
            now,
            offsetDays
        );
        SubscriptionConfig subscriptionConfig = plugin.getPluginConfig().subscription();
        double amount = SubscriptionRewardUtil.calculateRewardAmount(
            subscriptionConfig,
            days,
            msg -> plugin.getLogger().warning(msg)
        );
        return SubscriptionRewardUtil.formatAmount(amount);
    }

    @NotNull
    private String formatRewardTimeout(@Nullable Subscription subscription) {
        if (subscription == null) {
            return config.noTimeoutPlaceholder();
        }

        int cooldownDays = Math.max(1, plugin.getPluginConfig().subscription().rewardCooldownDays());
        Long millisLeft = calculateMillisLeft(subscription.getLastRewardClaimAt(), System.currentTimeMillis(), cooldownDays);
        if (millisLeft == null || millisLeft <= 0L) {
            return config.noTimeoutPlaceholder();
        }

        return formatDuration(millisLeft);
    }

    private Long calculateMillisLeft(@Nullable Timestamp lastClaimAt, long nowMillis, int cooldownDays) {
        if (lastClaimAt == null) {
            return null;
        }

        long nextClaimMillis = lastClaimAt.getTime() + TimeUnit.DAYS.toMillis(cooldownDays);
        if (nextClaimMillis <= nowMillis) {
            return 0L;
        }

        return nextClaimMillis - nowMillis;
    }

    @NotNull
    private String formatDuration(long millisLeft) {
        long totalMinutes = (millisLeft + TimeUnit.MINUTES.toMillis(1) - 1) / TimeUnit.MINUTES.toMillis(1);

        long days = totalMinutes / (24 * 60);
        long hours = (totalMinutes % (24 * 60)) / 60;
        long minutes = totalMinutes % 60;

        return config.rewardTimeoutFormat()
            .replace("{days}", String.valueOf(days))
            .replace("{hours}", String.valueOf(hours))
            .replace("{minutes}", String.valueOf(minutes));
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
