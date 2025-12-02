package ru.vkabz.civilizationSubscribe.config;

import space.arim.dazzleconf.annote.ConfComments;
import space.arim.dazzleconf.annote.ConfDefault;
import space.arim.dazzleconf.annote.ConfKey;
import space.arim.dazzleconf.annote.SubSection;

public interface PluginConfig {

    @ConfKey("debug")
    @ConfComments("Включить вывод отладочных сообщений")
    @ConfDefault.DefaultBoolean(true)
    boolean debug();

    @ConfKey("database")
    @ConfComments("Настройки подключения к базе данных")
    @SubSection
    DatabaseConfig database();

    @ConfKey("messages")
    @ConfComments("Сообщения плагина")
    @SubSection
    MessagesConfig messages();

    @ConfKey("subscription")
    @ConfComments("Настройки подписки по умолчанию")
    @SubSection
    SubscriptionConfig subscription();
}
