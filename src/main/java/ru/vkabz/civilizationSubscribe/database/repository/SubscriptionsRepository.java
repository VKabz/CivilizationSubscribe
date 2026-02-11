package ru.vkabz.civilizationSubscribe.database.repository;

import ru.vkabz.civilizationSubscribe.async.AsyncExecutor;
import ru.vkabz.civilizationSubscribe.database.Database;
import ru.vkabz.civilizationSubscribe.database.entity.Subscription;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Репозиторий для работы с таблицей subscriptions.
 */
public class SubscriptionsRepository {
    private final Database db;
    private final AsyncExecutor async;
    private final String table;

    public SubscriptionsRepository(Database db, AsyncExecutor async) {
        this.db = db;
        this.async = async;
        this.table = db.getSubscriptionsTable();
    }

    /**
     * Находит активную подписку игрока.
     * Подписка считается активной если:
     * 1. status = 'active'
     * 2. ИЛИ expiresAt > now (оплаченный период еще не истек)
     */
    public CompletableFuture<Optional<Subscription>> findActive(String playerUuid, long now) {
        return async.supplyAsync(() -> {
            String sql = "SELECT * FROM " + table +
                " WHERE userUuid = ? " +
                " AND (status = 'active' OR expiresAt > ?)" +
                " ORDER BY COALESCE(expiresAt, nextChargeAt) DESC LIMIT 1";
            try (var conn = db.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, playerUuid);
                stmt.setTimestamp(2, new Timestamp(now));
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) return Optional.of(map(rs));
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
            return Optional.empty();
        });
    }

    /**
     * Находит подписку со статусом 'active' или 'pending_*' (автоплатежная подписка).
     * Используется для проверки перед выдачей новой подписки администратором.
     */
    public CompletableFuture<Optional<Subscription>> findActiveRecurring(String playerUuid, long now) {
        return async.supplyAsync(() -> {
            String sql = "SELECT * FROM " + table +
                " WHERE userUuid = ? " +
                " AND (status = 'active' OR status LIKE 'pending_%')" +
                " AND (nextChargeAt > ? OR expiresAt > ?)" +
                " ORDER BY COALESCE(expiresAt, nextChargeAt) DESC LIMIT 1";
            try (var conn = db.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, playerUuid);
                stmt.setTimestamp(2, new Timestamp(now));
                stmt.setTimestamp(3, new Timestamp(now));
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) return Optional.of(map(rs));
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
            return Optional.empty();
        });
    }

    /**
     * Находит подписку игрока по UUID (любую, не только активную).
     */
    public CompletableFuture<Optional<Subscription>> findByUserUuid(String playerUuid) {
        return async.supplyAsync(() -> {
            String sql = "SELECT * FROM " + table + " WHERE userUuid = ? LIMIT 1";
            try (var conn = db.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, playerUuid);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) return Optional.of(map(rs));
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
            return Optional.empty();
        });
    }

    /**
     * Создает новую ручную подписку со статусом 'canceled'.
     */
    public CompletableFuture<Boolean> createManualSubscription(String playerUuid, String nickname, Timestamp expiresAt) {
        return async.supplyAsync(() -> {
            String sql = "INSERT INTO " + table + " (id, userUuid, nickname, productId, amount, email, status, expiresAt, createdAt, updatedAt) " +
                        "VALUES (?, ?, ?, 'subscription', 200.00, '', 'canceled', ?, NOW(), NOW())";
            try (var conn = db.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, java.util.UUID.randomUUID().toString());
                stmt.setString(2, playerUuid);
                stmt.setString(3, nickname);
                stmt.setTimestamp(4, expiresAt);
                return stmt.executeUpdate() > 0;
            } catch (SQLException e) {
                e.printStackTrace();
                return false;
            }
        });
    }

    /**
     * Обновляет дату окончания подписки.
     */
    public CompletableFuture<Boolean> updateExpiresAt(String subscriptionId, Timestamp newExpiresAt) {
        return async.supplyAsync(() -> {
            String sql = "UPDATE " + table + " SET expiresAt = ?, updatedAt = NOW() WHERE id = ?";
            try (var conn = db.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setTimestamp(1, newExpiresAt);
                stmt.setString(2, subscriptionId);
                return stmt.executeUpdate() > 0;
            } catch (SQLException e) {
                e.printStackTrace();
                return false;
            }
        });
    }

    private Subscription map(ResultSet rs) throws SQLException {
        Subscription sub = new Subscription();
        sub.setId(rs.getString("id"));
        sub.setUserUuid(rs.getString("userUuid"));
        sub.setNickname(rs.getString("nickname"));
        sub.setProductId(rs.getString("productId"));
        sub.setAmount(rs.getDouble("amount"));
        sub.setInterval(rs.getString("interval"));
        sub.setIntervalCount(rs.getInt("intervalCount"));
        sub.setCpSubscriptionId(rs.getString("cpSubscriptionId"));
        sub.setCpAccountId(rs.getString("cpAccountId"));
        sub.setCpRebillId(rs.getString("cpRebillId"));
        sub.setNextChargeAt(rs.getTimestamp("nextChargeAt"));
        sub.setLastChargeAt(rs.getTimestamp("lastChargeAt"));
        sub.setExpiresAt(rs.getTimestamp("expiresAt"));
        sub.setAttemptsInRow(rs.getInt("attemptsInRow"));
        sub.setStatus(rs.getString("status"));
        sub.setLastError(rs.getString("lastError"));
        sub.setCreatedAt(rs.getTimestamp("createdAt"));
        sub.setUpdatedAt(rs.getTimestamp("updatedAt"));
        sub.setEmail(rs.getString("email"));
        return sub;
    }
}
