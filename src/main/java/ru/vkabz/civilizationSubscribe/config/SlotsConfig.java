package ru.vkabz.civilizationSubscribe.config;

import space.arim.dazzleconf.annote.ConfComments;
import space.arim.dazzleconf.annote.ConfDefault;
import space.arim.dazzleconf.annote.ConfKey;

public interface SlotsConfig {

    @ConfKey("enabled")
    @ConfComments("Включить ограничение слотов с приоритетом для подписчиков")
    @ConfDefault.DefaultBoolean(true)
    boolean enabled();

    @ConfKey("max-regular-slots")
    @ConfComments({
        "Максимум обычных игроков (без подписки) онлайн.",
        "Подписчики считаются отдельно и могут заходить даже когда обычные слоты заняты."
    })
    @ConfDefault.DefaultInteger(100)
    int maxRegularSlots();

    @ConfKey("bypass-permission")
    @ConfComments("Право, позволяющее заходить в обход ограничения (для админов)")
    @ConfDefault.DefaultString("<#FFD24A>◆</#FFD24A> <#FFEDB8>civilizationsubscribe.slots.bypass.")
    String bypassPermission();
}
