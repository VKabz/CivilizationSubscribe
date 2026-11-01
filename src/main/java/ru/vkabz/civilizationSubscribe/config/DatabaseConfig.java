package ru.vkabz.civilizationSubscribe.config;

import space.arim.dazzleconf.annote.ConfComments;
import space.arim.dazzleconf.annote.ConfDefault;
import space.arim.dazzleconf.annote.ConfKey;
import space.arim.dazzleconf.annote.SubSection;

public interface DatabaseConfig {

    @ConfKey("host")
    @ConfComments("Хост внешней MySQL")
    @ConfDefault.DefaultString("<#FFD24A>◆</#FFD24A> <#FFEDB8>localhost.")
    String host();

    @ConfKey("port")
    @ConfComments("Порт MySQL")
    @ConfDefault.DefaultInteger(3306)
    int port();

    @ConfKey("database")
    @ConfComments("Имя базы данных")
    @ConfDefault.DefaultString("<#FFD24A>◆</#FFD24A> <#FFEDB8>civilization_subscribe.")
    String database();

    @ConfKey("username")
    @ConfComments("Пользователь MySQL")
    @ConfDefault.DefaultString("<#FFD24A>◆</#FFD24A> <#FFEDB8>user.")
    String username();

    @ConfKey("password")
    @ConfComments("Пароль MySQL")
    @ConfDefault.DefaultString("<#FFD24A>◆</#FFD24A> <#FFEDB8>password.")
    String password();

    @ConfKey("params")
    @ConfComments("Дополнительные параметры JDBC (строка после имени базы)")
    @ConfDefault.DefaultString("<#FFD24A>◆</#FFD24A> <#FFEDB8>?useSSL=false<#4FD1A5>llowPublicKeyRetrieval=true&serverTimezone=UTC<#FF6B6B>haracterEncoding=utf8.")
    String params();

    @ConfKey("pool")
    @ConfComments("Параметры пула соединений (если используется)")
    @SubSection
    PoolConfig pool();

    @ConfKey("tables")
    @ConfComments("Имена таблиц с подписками и платежами")
    @SubSection
    TableNamesConfig tables();
}
