package ru.vkabz.civilizationSubscribe.config;

import space.arim.dazzleconf.annote.ConfComments;
import space.arim.dazzleconf.annote.ConfDefault;
import space.arim.dazzleconf.annote.ConfKey;

public interface  PlaceholdersConfig {

    @ConfKey("badge-active")
    @ConfComments("Значок для игрока с активной подпиской")
    @ConfDefault.DefaultString("<#FFD24A>◆</#FFD24A> <#FFEDB8>⭐.")
    String badgeActive();

    @ConfKey("badge-inactive")
    @ConfComments("Значок для игрока без подписки")
    @ConfDefault.DefaultString("")
    String badgeInactive();

    @ConfKey("status-active")
    @ConfComments("Текст статуса при активной подписке")
    @ConfDefault.DefaultString("<#FFD24A>◆</#FFD24A> <#FFEDB8>Активна.")
    String statusActive();

    @ConfKey("status-inactive")
    @ConfComments("Текст статуса при отсутствии подписки")
    @ConfDefault.DefaultString("<#FFD24A>◆</#FFD24A> <#FFEDB8>Отсутствует.")
    String statusInactive();

    @ConfKey("date-format")
    @ConfComments("Формат даты окончания подписки (Java SimpleDateFormat)")
    @ConfDefault.DefaultString("<#FFD24A>◆</#FFD24A> <#FFEDB8>dd.MM.yyyy HH:mm.")
    String dateFormat();

    @ConfKey("no-subscription-placeholder")
    @ConfComments("Значение для даты когда подписки нет")
    @ConfDefault.DefaultString("<#FFD24A>◆</#FFD24A> <#FFEDB8>__.")
    String noSubscriptionPlaceholder();

    @ConfKey("no-timeout-placeholder")
    @ConfComments("Значение плейсхолдера таймаута, когда ожидания нет")
    @ConfDefault.DefaultString("<#FFD24A>◆</#FFD24A> <#FFEDB8>отсутствует.")
    String noTimeoutPlaceholder();

    @ConfKey("reward-timeout-format")
    @ConfComments("Формат вывода таймаута. Доступны {days}, {hours}, {minutes}")
    @ConfDefault.DefaultString("<#FFD24A>◆</#FFD24A> <#FFEDB8>{days} д. {hours} ч. {minutes} м.")
    String rewardTimeoutFormat();

    @ConfKey("reward-tomorrow-offset-days")
    @ConfComments("Смещение (в днях) для прогноза награды на завтра")
    @ConfDefault.DefaultInteger(1)
    int rewardTomorrowOffsetDays();

    @ConfKey("reward-in-days-offset")
    @ConfComments("Смещение (в днях) для плейсхолдера награды через N дней")
    @ConfDefault.DefaultInteger(15)
    int rewardInDaysOffset();
}
