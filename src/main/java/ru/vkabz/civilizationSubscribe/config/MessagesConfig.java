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

    @ConfKey("reward-disabled")
    @ConfDefault.DefaultString("&cПолучение награды временно отключено.")
    String rewardDisabled();

    @ConfKey("reward-no-subscription")
    @ConfDefault.DefaultString("&cНаграда доступна только при активной подписке.")
    String rewardNoSubscription();

    @ConfKey("reward-cooldown")
    @ConfDefault.DefaultString("&eНаграду можно получить позже. Осталось дней: &6{days_left}")
    String rewardCooldown();

    @ConfKey("reward-command-error")
    @ConfDefault.DefaultString("&cНе удалось выдать награду. Попробуйте позже.")
    String rewardCommandError();

    @ConfKey("reward-success")
    @ConfDefault.DefaultString("&aВы получили награду: &6{amount}&a. Непрерывная подписка: &e{days} дн.")
    String rewardSuccess();

    @ConfKey("server-full-kick")
    @ConfComments({
        "Сообщение при попытке зайти, когда обычные слоты заполнены.",
        "Доступные плейсхолдеры: {online}, {max}.",
        "Используйте \\n для перевода строки."
    })
    @ConfDefault.DefaultString("<gradient:#FF5555:#FFAA00><bold>⚠ Сервер переполнен ⚠</bold></gradient>\\n\\n<gray>Сейчас онлайн: <yellow>{online}</yellow> / <yellow>{max}</yellow> обычных слотов</gray>\\n\\n<green>✦ Игроки с <gold><bold>подпиской</bold></gold> заходят без ограничений ✦</green>\\n<aqua>https://gamai.ru/subscribe</aqua>\\n\\n<gray>Или подождите, пока кто-то выйдет.</gray>")
    String serverFullKick();

}
