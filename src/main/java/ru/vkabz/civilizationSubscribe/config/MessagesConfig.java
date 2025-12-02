package ru.vkabz.civilizationSubscribe.config;

import space.arim.dazzleconf.annote.ConfComments;
import space.arim.dazzleconf.annote.ConfDefault;
import space.arim.dazzleconf.annote.ConfKey;

public interface MessagesConfig {

    @ConfKey("prefix")
    @ConfComments("Префикс для сообщений плагина")
    @ConfDefault.DefaultString("&7[&aSubscribe&7]")
    String prefix();

    @ConfKey("no-permission")
    @ConfDefault.DefaultString("&cУ вас нет прав.")
    String noPermission();

    @ConfKey("player-only")
    @ConfDefault.DefaultString("&cТолько игроки могут использовать эту команду.")
    String playerOnly();

    @ConfKey("subscribed")
    @ConfDefault.DefaultString("&aПодписка оформлена до %date%. План: %plan%")
    String subscribed();

    @ConfKey("already-active")
    @ConfDefault.DefaultString("&eУ вас уже есть активная подписка до %date%")
    String alreadyActive();

    @ConfKey("cancelled")
    @ConfDefault.DefaultString("&aПодписка отменена.")
    String cancelled();
}
