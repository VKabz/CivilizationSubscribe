package ru.vkabz.civilizationSubscribe.database.repository;

import ru.vkabz.civilizationSubscribe.async.AsyncExecutor;
import ru.vkabz.civilizationSubscribe.database.Database;
import ru.vkabz.civilizationSubscribe.database.entity.Subscription;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Calendar;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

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
     * 1. expiresAt задан И expiresAt > now (оплаченный период действует, независимо от статуса)
     * 2. ИЛИ expiresAt не задан И status = 'active' (рекуррентная подписка без истечения)
     *
     * Логика соответствует NestJS: приоритет у expiresAt.
     */
    public CompletableFuture<Optional<Subscription>> findActive(String playerUuid, long now) {
        return async.supplyAsync(() -> {
            String sql = "SELECT * FROM " + table +
                " WHERE userUuid = ? " +
                " AND ((expiresAt IS NOT NULL AND expiresAt > ?) OR (expiresAt IS NULL AND status = 'active'))" +
                " ORDER BY COALESCE(expiresAt, nextChargeAt) DESC LIMIT 1";
            try (var conn = db.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, playerUuid);
                stmt.setTimestamp(2, new Timestamp(now));
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) return Optional.of(map(rs));
                }
            } catch (SQLException e) {
                // Ошибка БД — не то же самое, что «подписки нет»: иначе у подписчика снималась группа
                throw new CompletionException(e);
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
                // Ошибка БД — не то же самое, что «подписки нет»: иначе у подписчика снималась группа
                throw new CompletionException(e);
            }
            return Optional.empty();
        });
    }

    /**
     * Атомарно отмечает успешное получение награды.
     * Обновление выполнится только если от прошлого получения прошло не меньше cooldownDays.
     * afterMark выполняется в той же задаче сразу после отметки: выключение плагина его дождётся.
     */
    public CompletableFuture<Boolean> tryMarkRewardClaimed(String subscriptionId, Timestamp claimAt, int cooldownDays, Runnable afterMark) {
        return async.supplyAsync(() -> {
            String sql = "UPDATE " + table +
                " SET lastRewardClaimAt = ?, updatedAt = NOW() " +
                " WHERE id = ? " +
                " AND (lastRewardClaimAt IS NULL OR TIMESTAMPDIFF(DAY, lastRewardClaimAt, ?) >= ?)";

            try (var conn = db.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setTimestamp(1, claimAt);
                stmt.setString(2, subscriptionId);
                stmt.setTimestamp(3, claimAt);
                stmt.setInt(4, cooldownDays);
                boolean marked = stmt.executeUpdate() > 0;
                if (marked) {
                    afterMark.run();
                }
                return marked;
            } catch (SQLException e) {
                throw new CompletionException(e);
            }
        });
    }

    /**
     * Возвращает прежнюю дату получения, если награду выдать не удалось. Синхронно.
     */
    public void revertRewardClaim(String subscriptionId, Timestamp previousClaimAt) {
        String sql = "UPDATE " + table + " SET lastRewardClaimAt = ?, updatedAt = NOW() WHERE id = ?";
        try (var conn = db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, previousClaimAt);
            stmt.setString(2, subscriptionId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new CompletionException(e);
        }
    }

    /** Итог выдачи: новая дата окончания и была ли это уже существующая подписка. */
    public record GrantResult(Timestamp expiresAt, boolean extended) {
    }

    /**
     * Продлевает последнюю подписку игрока или создаёт ручную со статусом 'canceled'.
     * Строка блокируется на время транзакции: две одновременные выдачи складываются, а не затирают друг друга.
     */
    public CompletableFuture<GrantResult> grant(String playerUuid, String nickname, int months, long now) {
        return async.supplyAsync(() -> {
            try (var conn = db.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    GrantResult result = grant(conn, playerUuid, nickname, months, now);
                    conn.commit();
                    return result;
                } catch (SQLException | RuntimeException e) {
                    conn.rollback();
                    throw e;
                }
            } catch (SQLException e) {
                throw new CompletionException(e);
            }
        });
    }

    private GrantResult grant(Connection conn, String playerUuid, String nickname, int months, long now) throws SQLException {
        String select = "SELECT id, expiresAt FROM " + table + " WHERE userUuid = ? ORDER BY createdAt DESC LIMIT 1 FOR UPDATE";
        try (PreparedStatement stmt = conn.prepareStatement(select)) {
            stmt.setString(1, playerUuid);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Timestamp expiresAt = extend(rs.getTimestamp("expiresAt"), now, months);
                    String update = "UPDATE " + table + " SET expiresAt = ?, updatedAt = NOW() WHERE id = ?";
                    try (PreparedStatement updateStmt = conn.prepareStatement(update)) {
                        updateStmt.setTimestamp(1, expiresAt);
                        updateStmt.setString(2, rs.getString("id"));
                        updateStmt.executeUpdate();
                    }
                    return new GrantResult(expiresAt, true);
                }
            }
        }

        Timestamp expiresAt = extend(null, now, months);
        String insert = "INSERT INTO " + table + " (id, userUuid, nickname, productId, amount, email, status, expiresAt, createdAt, updatedAt) " +
            "VALUES (?, ?, ?, 'subscription', 200.00, '', 'canceled', ?, NOW(), NOW())";
        try (PreparedStatement stmt = conn.prepareStatement(insert)) {
            stmt.setString(1, java.util.UUID.randomUUID().toString());
            stmt.setString(2, playerUuid);
            stmt.setString(3, nickname);
            stmt.setTimestamp(4, expiresAt);
            stmt.executeUpdate();
        }
        return new GrantResult(expiresAt, false);
    }

    /** Если дата окончания в будущем, добавляем к ней, иначе к текущему времени. */
    static Timestamp extend(Timestamp currentExpiresAt, long now, int months) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(currentExpiresAt == null ? now : Math.max(now, currentExpiresAt.getTime()));
        cal.add(Calendar.MONTH, months);
        return new Timestamp(cal.getTimeInMillis());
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
        sub.setContinuousActiveSince(rs.getTimestamp("continuousActiveSince"));
        sub.setLastRewardClaimAt(rs.getTimestamp("lastRewardClaimAt"));
        sub.setSubscriptionCanceledAt(rs.getTimestamp("subscriptionCanceledAt"));
        sub.setAttemptsInRow(rs.getInt("attemptsInRow"));
        sub.setStatus(rs.getString("status"));
        sub.setLastError(rs.getString("lastError"));
        sub.setCreatedAt(rs.getTimestamp("createdAt"));
        sub.setUpdatedAt(rs.getTimestamp("updatedAt"));
        sub.setEmail(rs.getString("email"));
        return sub;
    }
}
