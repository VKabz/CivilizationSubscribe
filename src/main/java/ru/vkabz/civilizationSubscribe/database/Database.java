package ru.vkabz.civilizationSubscribe.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import ru.vkabz.civilizationSubscribe.CivilizationSubscribe;
import ru.vkabz.civilizationSubscribe.async.AsyncExecutor;
import ru.vkabz.civilizationSubscribe.config.DatabaseConfig;
import ru.vkabz.civilizationSubscribe.config.PoolConfig;
import ru.vkabz.civilizationSubscribe.config.TableNamesConfig;
import ru.vkabz.civilizationSubscribe.database.repository.SubscriptionsRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Отвечает за подключение к БД и инициализацию таблиц/репозиториев.
 */
public class Database {
    private final CivilizationSubscribe plugin;
    private final DatabaseConfig config;
    private final TableNamesConfig tables;
    @Getter
    private final AsyncExecutor async;

    private HikariDataSource dataSource;

    @Getter
    private SubscriptionsRepository subscriptionsRepository;

    public Database(@NotNull CivilizationSubscribe plugin, @NotNull DatabaseConfig config) {
        this.plugin = plugin;
        this.config = config;
        this.tables = config.tables();
        this.async = new AsyncExecutor();
    }

    public void connect() throws SQLException {
        try {
            initConnection();
            initRepositories();
            plugin.getLogger().info("✓ База данных подключена");
        } catch (Exception e) {
            plugin.getLogger().severe("✗ Ошибка подключения БД: " + e.getMessage());
            throw new SQLException(e);
        }
    }

    private void initConnection() throws Exception {
        loadDriver();

        HikariConfig hikariConfig = new HikariConfig();
        hikariConfig.setJdbcUrl(buildUrl());
        hikariConfig.setUsername(config.username());
        hikariConfig.setPassword(config.password());

        PoolConfig poolConfig = config.pool();
        hikariConfig.setMaximumPoolSize(poolConfig.maxPoolSize());
        hikariConfig.setMinimumIdle(poolConfig.minIdle());
        hikariConfig.setConnectionTimeout(poolConfig.connectionTimeout());
        hikariConfig.setIdleTimeout(poolConfig.idleTimeout());
        hikariConfig.setMaxLifetime(poolConfig.maxLifetime());
        hikariConfig.setAutoCommit(true);
        hikariConfig.setPoolName("CivilizationSubscribe-Pool");

        dataSource = new HikariDataSource(hikariConfig);
    }

    private String buildUrl() {
        String params = config.params();
        if (params != null && !params.isBlank() && !params.startsWith("?")) {
            params = "?" + params;
        }
        return "jdbc:mysql://" + config.host() + ":" + config.port() + "/" + config.database() +
            (params == null ? "" : params);
    }

    private void loadDriver() throws ClassNotFoundException {
        Class.forName("com.mysql.cj.jdbc.Driver");
    }

    private void initRepositories() {
        this.subscriptionsRepository = new SubscriptionsRepository(this, async);
    }

    public Connection getConnection() throws SQLException {
        if (dataSource == null || dataSource.isClosed()) {
            throw new SQLException("DataSource не инициализирован или закрыт");
        }
        return dataSource.getConnection();
    }

    public void executeUpdate(String sql, Object... params) throws SQLException {
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                stmt.setObject(i + 1, params[i]);
            }
            stmt.executeUpdate();
        }
    }

    public void disconnect() {
        try {
            if (dataSource != null && !dataSource.isClosed()) {
                dataSource.close();
                plugin.getLogger().info("✓ База данных отключена");
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Ошибка при закрытии БД: " + e.getMessage());
        }
    }

    public String getSubscriptionsTable() {
        return tables.subscriptions();
    }

    public String getSubscriptionPaymentsTable() {
        return tables.subscriptionPayments();
    }
}
