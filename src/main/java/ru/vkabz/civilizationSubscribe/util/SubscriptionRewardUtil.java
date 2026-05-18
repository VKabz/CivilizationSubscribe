package ru.vkabz.civilizationSubscribe.util;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ru.vkabz.civilizationSubscribe.config.SubscriptionConfig;
import ru.vkabz.civilizationSubscribe.database.entity.Subscription;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public final class SubscriptionRewardUtil {

    private SubscriptionRewardUtil() {
    }

    public static long continuousDays(@Nullable Subscription subscription, long nowMillis) {
        if (subscription == null) {
            return 0L;
        }
        return continuousDays(subscription.getContinuousActiveSince(), nowMillis);
    }

    public static long continuousDays(@Nullable Timestamp continuousActiveSince, long nowMillis) {
        if (continuousActiveSince == null) {
            return 0L;
        }

        long startMillis = continuousActiveSince.getTime();
        if (startMillis > nowMillis) {
            return 0L;
        }

        long fullDays = TimeUnit.MILLISECONDS.toDays(nowMillis - startMillis);
        return fullDays + 1L;
    }

    public static long continuousDaysWithOffset(
        @Nullable Timestamp continuousActiveSince,
        long nowMillis,
        int offsetDays
    ) {
        if (offsetDays <= 0) {
            return continuousDays(continuousActiveSince, nowMillis);
        }
        long shiftedNow = nowMillis + TimeUnit.DAYS.toMillis(offsetDays);
        return continuousDays(continuousActiveSince, shiftedNow);
    }

    public static double calculateRewardAmount(
        @NotNull SubscriptionConfig config,
        long continuousDays,
        @NotNull Consumer<String> warningSink
    ) {
        double amount = Math.max(0.0D, config.rewardBaseAmount());

        for (RewardTier tier : parseTiers(config.rewardTiers(), warningSink)) {
            if (continuousDays >= tier.minDays()) {
                amount = tier.amount();
            }
        }

        double maxAmount = config.rewardMaxAmount();
        if (maxAmount > 0.0D) {
            amount = Math.min(amount, maxAmount);
        }

        return Math.max(0.0D, amount);
    }

    @NotNull
    private static List<RewardTier> parseTiers(
        @Nullable List<String> rawTiers,
        @NotNull Consumer<String> warningSink
    ) {
        List<RewardTier> tiers = new ArrayList<>();
        if (rawTiers == null) {
            return tiers;
        }

        for (String raw : rawTiers) {
            if (raw == null || raw.isBlank()) {
                continue;
            }

            String[] split = raw.split(":");
            if (split.length != 2) {
                warningSink.accept("Некорректный reward-tier: " + raw + ". Ожидается формат minDays:amount");
                continue;
            }

            try {
                int minDays = Integer.parseInt(split[0].trim());
                double amount = Double.parseDouble(split[1].trim().replace(',', '.'));
                if (minDays < 0 || amount < 0.0D) {
                    warningSink.accept("Пропущен reward-tier с отрицательным значением: " + raw);
                    continue;
                }
                tiers.add(new RewardTier(minDays, amount));
            } catch (NumberFormatException e) {
                warningSink.accept("Некорректные числа в reward-tier: " + raw);
            }
        }

        tiers.sort(Comparator.comparingInt(RewardTier::minDays));
        return tiers;
    }

    @NotNull
    public static String formatAmount(double amount) {
        if (Math.floor(amount) == amount) {
            return String.format("%.0f", amount);
        }
        return String.format(java.util.Locale.US, "%.2f", amount);
    }

    private record RewardTier(int minDays, double amount) {
    }
}
