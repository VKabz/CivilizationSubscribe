package ru.vkabz.civilizationSubscribe.database.entity;

/**
 * Статусы подписки (соответствует NestJS enum).
 */
public enum SubscriptionStatus {
    /**
     * Ожидание первого платежа (новая подписка)
     */
    PENDING_FIRST("pending_first"),

    /**
     * Активная подписка
     */
    ACTIVE("active"),

    /**
     * Просроченная подписка (проблемы с оплатой)
     */
    PAST_DUE("past_due"),

    /**
     * Провалена (не удалось оплатить)
     */
    FAILED("failed"),

    /**
     * Отменена пользователем
     */
    CANCELED("canceled"),

    /**
     * Истекла
     */
    EXPIRED("expired");

    private final String value;

    SubscriptionStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static SubscriptionStatus fromString(String status) {
        for (SubscriptionStatus s : values()) {
            if (s.value.equals(status)) {
                return s;
            }
        }
        return null;
    }

    /**
     * Проверяет, является ли подписка активной
     */
    public boolean isActive() {
        return this == PENDING_FIRST || this == ACTIVE;
    }
}
