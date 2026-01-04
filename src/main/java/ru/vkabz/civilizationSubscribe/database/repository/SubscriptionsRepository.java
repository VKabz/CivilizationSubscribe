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
     * 1. (status = 'active' ИЛИ status начинается с 'pending_') И nextChargeAt > now
     * 2. ИЛИ (status = 'canceled' ИЛИ 'expired') И expiresAt > now
     *    (подписка отменена, но оплаченный период еще действует)
     */
    public CompletableFuture<Optional<Subscription>> findActive(String playerUuid, long now) {
        return async.supplyAsync(() -> {
            String sql = "SELECT * FROM " + table +
                " WHERE userUuid = ? " +
                " AND (" +
                "   ((status = 'active' OR status LIKE 'pending_%') AND nextChargeAt > ?)" +
                "   OR ((status = 'canceled' OR status = 'expired') AND expiresAt > ?)" +
                " )" +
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
