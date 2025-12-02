package ru.vkabz.civilizationSubscribe.database.repository;

import ru.vkabz.civilizationSubscribe.async.AsyncExecutor;
import ru.vkabz.civilizationSubscribe.database.Database;
import ru.vkabz.civilizationSubscribe.database.entity.Subscription;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Базовый пример репозитория для таблицы subscriptions.
 */
public class SubscriptionsRepository {
    private final Database db;
    private final AsyncExecutor async;

    public SubscriptionsRepository(Database db, AsyncExecutor async) {
        this.db = db;
        this.async = async;
    }

    public CompletableFuture<Optional<Subscription>> findActive(String playerUuid, long now) {
        return async.supplyAsync(() -> {
            String sql = "SELECT * FROM subscriptions WHERE player_uuid = ? AND expires_at > ? ORDER BY expires_at DESC LIMIT 1";
            try (PreparedStatement stmt = db.getConnection().prepareStatement(sql)) {
                stmt.setString(1, playerUuid);
                stmt.setLong(2, now);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) return Optional.of(map(rs));
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
            return Optional.empty();
        });
    }

    public CompletableFuture<Integer> save(Subscription sub) {
        return async.supplyAsync(() -> {
            try (PreparedStatement stmt = db.getConnection().prepareStatement(
                "INSERT INTO subscriptions (player_uuid, plan, started_at, expires_at, auto_renew, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
                stmt.setString(1, sub.getPlayerUuid());
                stmt.setString(2, sub.getPlan());
                stmt.setLong(3, sub.getStartedAt());
                stmt.setLong(4, sub.getExpiresAt());
                stmt.setBoolean(5, sub.isAutoRenew());
                stmt.setLong(6, sub.getCreatedAt());
                stmt.setLong(7, sub.getUpdatedAt());
                stmt.executeUpdate();
                try (ResultSet keys = stmt.getGeneratedKeys()) {
                    if (keys.next()) return keys.getInt(1);
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
            return null;
        });
    }

    private Subscription map(ResultSet rs) throws SQLException {
        Subscription sub = new Subscription();
        sub.setId(rs.getInt("id"));
        sub.setPlayerUuid(rs.getString("player_uuid"));
        sub.setPlan(rs.getString("plan"));
        sub.setStartedAt(rs.getLong("started_at"));
        sub.setExpiresAt(rs.getLong("expires_at"));
        sub.setAutoRenew(rs.getBoolean("auto_renew"));
        sub.setCreatedAt(rs.getLong("created_at"));
        sub.setUpdatedAt(rs.getLong("updated_at"));
        return sub;
    }
}
