package ru.vkabz.civilizationSubscribe.config;

import space.arim.dazzleconf.annote.ConfComments;
import space.arim.dazzleconf.annote.ConfDefault;
import space.arim.dazzleconf.annote.ConfKey;

public interface DatabaseConfig {

    @ConfKey("type")
    @ConfComments("Тип базы данных: sqlite или mysql")
    @ConfDefault.DefaultString("mysql")
    String type();

    @ConfKey("file")
    @ConfComments("Путь к файлу SQLite (используется только для sqlite)")
    @ConfDefault.DefaultString("database.db")
    String file();

    @ConfKey("host")
    @ConfComments("Хост MySQL")
    @ConfDefault.DefaultString("localhost")
    String host();

    @ConfKey("port")
    @ConfComments("Порт MySQL")
    @ConfDefault.DefaultInteger(3306)
    int port();

    @ConfKey("database")
    @ConfComments("Имя базы данных")
    @ConfDefault.DefaultString("civilization_subscribe")
    String database();

    @ConfKey("username")
    @ConfComments("Пользователь MySQL")
    @ConfDefault.DefaultString("root")
    String username();

    @ConfKey("password")
    @ConfComments("Пароль MySQL")
    @ConfDefault.DefaultString("")
    String password();
}
