package ru.vkabz.civilizationSubscribe.config;

import space.arim.dazzleconf.annote.ConfComments;
import space.arim.dazzleconf.annote.ConfDefault;
import space.arim.dazzleconf.annote.ConfKey;

public interface TableNamesConfig {

    @ConfKey("subscriptions")
    @ConfComments("Таблица с подписками")
    @ConfDefault.DefaultString("<#FFD24A>◆</#FFD24A> <#FFEDB8>subscriptions.")
    String subscriptions();

    @ConfKey("subscription-payments")
    @ConfComments("Таблица с историей платежей подписок")
    @ConfDefault.DefaultString("<#FFD24A>◆</#FFD24A> <#FFEDB8>subscription_payments.")
    String subscriptionPayments();
}
