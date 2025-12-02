package ru.vkabz.civilizationSubscribe.config;

import space.arim.dazzleconf.annote.ConfComments;
import space.arim.dazzleconf.annote.ConfDefault;
import space.arim.dazzleconf.annote.ConfKey;

public interface SubscriptionConfig {

    @ConfKey("default-plan")
    @ConfComments("Название плана по умолчанию")
    @ConfDefault.DefaultString("basic")
    String defaultPlan();

    @ConfKey("default-duration-days")
    @ConfComments("Сколько дней действует подписка по умолчанию")
    @ConfDefault.DefaultInteger(30)
    int defaultDurationDays();

    @ConfKey("auto-renew")
    @ConfComments("Включено ли авто-продление по умолчанию")
    @ConfDefault.DefaultBoolean(false)
    boolean autoRenew();
}
