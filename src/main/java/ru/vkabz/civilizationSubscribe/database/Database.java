package ru.vkabz.civilizationSubscribe.database;

import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import ru.vkabz.civilizationSubscribe.CivilizationSubscribe;
import ru.vkabz.civilizationSubscribe.async.AsyncExecutor;
import ru.vkabz.civilizationSubscribe.config.DatabaseConfig;
import ru.vkabz.civilizationSubscribe.database.repository.SubscriptionsRepository;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Отвечает за подключение к БД и инициализацию таблиц/репозиториев.
 */
public class Database {
    private final CivilizationSubscribe plugin;
    private final DatabaseConfig config;
    private final AsyncExecutor async;
    @Getter
    private Connection connection;

    @Getter
    private SubscriptionsRepository subscriptionsRepository;

    public Database(@NotNull CivilizationSubscribe plugin, @NotNull DatabaseConfig config) {
        this.plugin = plugin;
        this.config = config;
        this.async = new AsyncExecutor(plugin);
    }

    public void connect() throws SQLException {
        try {
            initConnection();
            createTables();
            initRepositories();
            plugin.getLogger().info("✓ База данных подключена");
        } catch (Exception e) {
            plugin.getLogger().severe("✗ Ошибка подключения БД: " + e.getMessage());
            throw new SQLException(e);
        }
    }

    private void initConnection() throws Exception {
        String dbType = config.type();
        String url = buildUrl(dbType);
        loadDriver(dbType);

        if ("sqlite".equalsIgnoreCase(dbType)) {
            connection = DriverManager.getConnection(url);
        } else {
            connection = DriverManager.getConnection(url, config.username(), config.password());
        }
        connection.setAutoCommit(true);
    }

    private String buildUrl(String dbType) {
        if ("sqlite".equalsIgnoreCase(dbType)) {
            File dir = plugin.getDataFolder();
            if (!dir.exists()) dir.mkdirs();
            return "jdbc:sqlite:" + new File(dir, config.file()).getAbsolutePath();
        }
        if ("mysql".equalsIgnoreCase(dbType)) {
            return "jdbc:mysql://" + config.host() + ":" + config.port() + "/" + config.database() +
                "?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
        }
        throw new IllegalArgumentException("Неподдерживаемый тип БД: " + dbType);
    }

    private void loadDriver(String dbType) throws ClassNotFoundException {
        if ("sqlite".equalsIgnoreCase(dbType)) {
            Class.forName("org.sqlite.JDBC");
        } else if ("mysql".equalsIgnoreCase(dbType)) {
            Class.forName("com.mysql.cj.jdbc.Driver");
        }
    }

    private void createTables() throws SQLException {
        if ("sqlite".equalsIgnoreCase(config.type())) {
            createSqliteTables();
        } else {
            createMysqlTables();
        }
    }

    private void createSqliteTables() throws SQLException {
        executeUpdate("""
                CREATE TABLE IF NOT EXISTS subscriptions (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    player_uuid TEXT NOT NULL,
                    plan TEXT NOT NULL,
                    started_at INTEGER NOT NULL,
                    expires_at INTEGER NOT NULL,
                    auto_renew INTEGER DEFAULT 0,
                    created_at INTEGER NOT NULL,
                    updated_at INTEGER NOT NULL
                )
                """);
    }

    private void createMysqlTables() throws SQLException {
        executeUpdate("""
                CREATE TABLE IF NOT EXISTS subscriptions (
                    id INTEGER PRIMARY KEY AUTO_INCREMENT,
                    player_uuid VARCHAR(36) NOT NULL,
                    plan VARCHAR(64) NOT NULL,
                    started_at BIGINT NOT NULL,
                    expires_at BIGINT NOT NULL,
                    auto_renew TINYINT(1) DEFAULT 0,
                    created_at BIGINT NOT NULL,
                    updated_at BIGINT NOT NULL,
                    KEY idx_player (player_uuid)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                """);
    }

    private void initRepositories() {
        this.subscriptionsRepository = new SubscriptionsRepository(this, async);
    }

    public void executeUpdate(String sql, Object... params) throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                stmt.setObject(i + 1, params[i]);
            }
            stmt.executeUpdate();
        }
    }

    public void disconnect() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                plugin.getLogger().info("✓ База данных отключена");
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("Ошибка при закрытии БД: " + e.getMessage());
        }
    }
}
