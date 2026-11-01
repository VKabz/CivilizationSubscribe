package ru.vkabz.civilizationSubscribe.config;

import space.arim.dazzleconf.annote.ConfComments;
import space.arim.dazzleconf.annote.ConfDefault;
import space.arim.dazzleconf.annote.ConfKey;

public interface SyncConfig {

    @ConfKey("sync-on-join")
    @ConfComments("Синхронизировать подписку при входе игрока на сервер")
    @ConfDefault.DefaultBoolean(true)
    boolean syncOnJoin();

    @ConfKey("auto-sync-enabled")
    @ConfComments("Включить автоматическую периодическую синхронизацию подписок")
    @ConfDefault.DefaultBoolean(false)
    boolean autoSyncEnabled();

    @ConfKey("auto-sync-interval")
    @ConfComments("Интервал автоматической синхронизации в секундах")
    @ConfDefault.DefaultInteger(300)
    int autoSyncInterval();

    @ConfKey("subscription-group")
    @ConfComments("Группа LuckPerms которая выдается игрокам с активной подпиской")
    @ConfDefault.DefaultString("<#FFD24A>◆</#FFD24A> <#FFEDB8>vip.")
    String subscriptionGroup();
}
