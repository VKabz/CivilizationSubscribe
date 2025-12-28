package ru.vkabz.civilizationSubscribe.database.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;

/**
 * Entity для таблицы subscription_payments.
 * Хранит историю платежей по подпискам.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionPayment {
    private String id;
    private String subscriptionId;
    private Double amount;
    private String status; // 'success' или 'fail'
    private String cpTransactionId;
    private Integer attempt;
    private String error;
    private Timestamp createdAt;
}
