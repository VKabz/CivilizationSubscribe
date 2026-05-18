package ru.vkabz.civilizationSubscribe.database.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Subscription {
    private String id;
    private String userUuid;
    private String nickname;
    private String productId;
    private Double amount;
    private String interval;
    private Integer intervalCount;
    private String cpSubscriptionId;
    private String cpAccountId;
    private String cpRebillId;
    private Timestamp nextChargeAt;
    private Timestamp lastChargeAt;
    private Timestamp expiresAt;
    private Timestamp continuousActiveSince;
    private Timestamp lastRewardClaimAt;
    private Timestamp subscriptionCanceledAt;
    private Integer attemptsInRow;
    private String status;
    private String lastError;
    private Timestamp createdAt;
    private Timestamp updatedAt;
    private String email;
}
