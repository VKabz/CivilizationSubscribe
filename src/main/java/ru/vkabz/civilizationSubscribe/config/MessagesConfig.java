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

    @ConfKey("grant-usage")
    @ConfDefault.DefaultString("&cИспользование: /subadmin grant <игрок> <месяцы>")
    String grantUsage();

    @ConfKey("player-not-found")
    @ConfDefault.DefaultString("&cИгрок не найден.")
    String playerNotFound();

    @ConfKey("invalid-months")
    @ConfDefault.DefaultString("&cНеверное количество месяцев. Укажите число от 1 до 12.")
    String invalidMonths();

    @ConfKey("already-has-active")
    @ConfDefault.DefaultString("&cУ игрока &e{player} &cуже есть активная подписка!")
    String alreadyHasActive();

    @ConfKey("grant-success")
    @ConfDefault.DefaultString("&aИгроку &e{player} &aвыдана подписка на &e{months} &aмес. До: &e{expires}")
    String grantSuccess();

    @ConfKey("grant-extended")
    @ConfDefault.DefaultString("&aПодписка игрока &e{player} &aпродлена на &e{months} &aмес. До: &e{expires}")
    String grantExtended();

    @ConfKey("grant-error")
    @ConfDefault.DefaultString("&cОшибка при выдаче подписки. Проверьте консоль.")
    String grantError();

}
