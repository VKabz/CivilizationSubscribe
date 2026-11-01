package ru.vkabz.civilizationSubscribe.config;

import space.arim.dazzleconf.annote.ConfComments;
import space.arim.dazzleconf.annote.ConfDefault;
import space.arim.dazzleconf.annote.ConfKey;

public interface MessagesConfig {

    @ConfKey("prefix")
    @ConfComments("Префикс для сообщений плагина")
    @ConfDefault.DefaultString("")
    String prefix();

    @ConfKey("no-permission")
    @ConfDefault.DefaultString("<#FF6B6B>✖</#FF6B6B> <#FFD3CC>У вас нет прав.")
    String noPermission();

    @ConfKey("player-only")
    @ConfDefault.DefaultString("<#FF6B6B>✖</#FF6B6B> <#FFD3CC>Только игроки могут использовать эту команду.")
    String playerOnly();

    @ConfKey("grant-usage")
    @ConfDefault.DefaultString("<#FF6B6B>✖</#FF6B6B> <#FFD3CC>Использование: <click:run_command:'/subadmin'><hover:show_text:'<#FFEDB8>Нажмите, чтобы открыть'><#70D6FF><u>/subadmin</u></#70D6FF></hover></click> grant <игрок> <месяцы>")
    String grantUsage();

    @ConfKey("player-not-found")
    @ConfDefault.DefaultString("<#FF6B6B>✖</#FF6B6B> <#FFD3CC>Игрок не найден.")
    String playerNotFound();

    @ConfKey("invalid-months")
    @ConfDefault.DefaultString("<#FF6B6B>✖</#FF6B6B> <#FFD3CC>Неверное количество месяцев. Укажите число от 1 до 12.")
    String invalidMonths();

    @ConfKey("already-has-active")
    @ConfDefault.DefaultString("<#FF6B6B>✖</#FF6B6B> <#FFD3CC>У игрока <#FF8A7A>{player} <#FF8A7A>уже есть активная подписка.")
    String alreadyHasActive();

    @ConfKey("grant-success")
    @ConfDefault.DefaultString("<#4FD1A5>✔</#4FD1A5> <#D2F7E8>Игроку <#4FD1A5>{player} <#4FD1A5>выдана подписка на <#4FD1A5>{months} <#4FD1A5>мес. До: <#4FD1A5>{expires}.")
    String grantSuccess();

    @ConfKey("grant-extended")
    @ConfDefault.DefaultString("<#4FD1A5>✔</#4FD1A5> <#D2F7E8>Подписка игрока <#4FD1A5>{player} <#4FD1A5>продлена на <#4FD1A5>{months} <#4FD1A5>мес. До: <#4FD1A5>{expires}.")
    String grantExtended();

    @ConfKey("grant-error")
    @ConfDefault.DefaultString("<#FF6B6B>✖</#FF6B6B> <#FFD3CC>Ошибка при выдаче подписки. Проверьте консоль.")
    String grantError();

    @ConfKey("reward-disabled")
    @ConfDefault.DefaultString("<#FF6B6B>✖</#FF6B6B> <#FFD3CC>Получение награды временно отключено.")
    String rewardDisabled();

    @ConfKey("reward-no-subscription")
    @ConfDefault.DefaultString("<#FF6B6B>✖</#FF6B6B> <#FFD3CC>Награда доступна только при активной подписке.")
    String rewardNoSubscription();

    @ConfKey("reward-cooldown")
    @ConfDefault.DefaultString("<#FFD24A>⌚</#FFD24A> <#FFEDB8>Награду можно получить позже. Осталось дней: <#FFD24A>{days_left}.")
    String rewardCooldown();

    @ConfKey("reward-command-error")
    @ConfDefault.DefaultString("<#FF6B6B>✖</#FF6B6B> <#FFD3CC>Не удалось выдать награду. Попробуйте позже.")
    String rewardCommandError();

    @ConfKey("reward-success")
    @ConfDefault.DefaultString("<#4FD1A5>✔</#4FD1A5> <#D2F7E8>Вы получили награду: <#4FD1A5>{amount}<#4FD1A5>. Непрерывная подписка: <#4FD1A5>{days} дн.")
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
