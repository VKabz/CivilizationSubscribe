package ru.vkabz.civilizationSubscribe.config;

import space.arim.dazzleconf.annote.ConfComments;
import space.arim.dazzleconf.annote.ConfDefault;
import space.arim.dazzleconf.annote.ConfKey;

public interface TableNamesConfig {

    @ConfKey("subscriptions")
    @ConfComments("Таблица с подписками")
    @ConfDefault.DefaultString("subscriptions")
    String subscriptions();

    @ConfKey("subscription-payments")
    @ConfComments("Таблица с историей платежей подписок")
    @ConfDefault.DefaultString("subscription_payments")
    String subscriptionPayments();
}
