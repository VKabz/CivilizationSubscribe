package ru.vkabz.civilizationSubscribe.config;

import space.arim.dazzleconf.annote.ConfComments;
import space.arim.dazzleconf.annote.ConfDefault;
import space.arim.dazzleconf.annote.ConfKey;

public interface PoolConfig {

    @ConfKey("max-pool-size")
    @ConfComments("Максимальное количество соединений в пуле")
    @ConfDefault.DefaultInteger(10)
    int maxPoolSize();

    @ConfKey("min-idle")
    @ConfComments("Минимум простаивающих соединений")
    @ConfDefault.DefaultInteger(2)
    int minIdle();

    @ConfKey("connection-timeout")
    @ConfComments("Таймаут ожидания подключения (мс)")
    @ConfDefault.DefaultInteger(30000)
    int connectionTimeout();

    @ConfKey("idle-timeout")
    @ConfComments("Таймаут простоя подключения (мс)")
    @ConfDefault.DefaultInteger(600000)
    int idleTimeout();

    @ConfKey("max-lifetime")
    @ConfComments("Максимальное время жизни подключения (мс)")
    @ConfDefault.DefaultInteger(1800000)
    int maxLifetime();
}
