package ru.vkabz.civilizationSubscribe.config;

import space.arim.dazzleconf.annote.ConfComments;
import space.arim.dazzleconf.annote.ConfDefault;
import space.arim.dazzleconf.annote.ConfHeader;
import space.arim.dazzleconf.annote.ConfKey;
import space.arim.dazzleconf.annote.SubSection;

@ConfHeader({
        "CivilizationSubscribe - настройки",
        "Конфиг генерируется автоматически dazzleconf"
})
public interface PluginConfig {

    @ConfKey("debug")
    @ConfComments("Включить подробные логи")
    @ConfDefault.DefaultBoolean(false)
    boolean debug();

    @ConfKey("database")
    @ConfComments("Подключение к внешней MySQL с таблицами subscriptions и subscription_payments")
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

    @ConfKey("placeholders")
    @ConfComments("Настройки плейсхолдеров PlaceholderAPI")
    @SubSection
    PlaceholdersConfig placeholders();

    @ConfKey("sync")
    @ConfComments("Синхронизация подписок с группами LuckPerms")
    @SubSection
    SyncConfig sync();

    @ConfKey("slots")
    @ConfComments("Ограничение слотов с приоритетным входом для подписчиков")
    @SubSection
    SlotsConfig slots();
}
