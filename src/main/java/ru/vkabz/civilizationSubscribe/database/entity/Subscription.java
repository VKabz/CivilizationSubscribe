package ru.vkabz.civilizationSubscribe.database.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Subscription {
    private Integer id;
    private String playerUuid;
    private String plan;
    private long startedAt;
    private long expiresAt;
    private boolean autoRenew;
    private long createdAt;
    private long updatedAt;
}
