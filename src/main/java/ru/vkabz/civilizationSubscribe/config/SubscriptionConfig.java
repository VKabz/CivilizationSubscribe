package ru.vkabz.civilizationSubscribe.config;

import space.arim.dazzleconf.annote.ConfComments;
import space.arim.dazzleconf.annote.ConfDefault;
import space.arim.dazzleconf.annote.ConfKey;

import java.util.List;

public interface SubscriptionConfig {

    @ConfKey("reward-enabled")
    @ConfComments("Включить выдачу награды за непрерывную активную подписку")
    @ConfDefault.DefaultBoolean(true)
    boolean rewardEnabled();

    @ConfKey("reward-cooldown-days")
    @ConfComments("Интервал между получениями награды (в днях)")
    @ConfDefault.DefaultInteger(15)
    int rewardCooldownDays();

    @ConfKey("reward-base-amount")
    @ConfComments("Базовая сумма награды, если ни один порог из reward-tiers не достигнут")
    @ConfDefault.DefaultDouble(0.0)
    double rewardBaseAmount();

    @ConfKey("reward-max-amount")
    @ConfComments("Верхний лимит суммы награды")
    @ConfDefault.DefaultDouble(2000.0)
    double rewardMaxAmount();

    @ConfKey("reward-tiers")
    @ConfComments("Пороги награды в формате minDays:amount, например 30:150")
    @ConfDefault.DefaultStrings({"15:100", "30:150", "60:250", "90:400"})
    List<String> rewardTiers();

    @ConfKey("reward-dispatch-commands")
    @ConfComments("Консольные команды выдачи награды. Доступны плейсхолдеры: {player}, {uuid}, {amount}, {days}")
    @ConfDefault.DefaultStrings({"money add {player} {amount}"})
    List<String> rewardDispatchCommands();

}
