package ru.vkabz.civilizationSubscribe.database.repository;

import org.junit.jupiter.api.Test;

import java.sql.Timestamp;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GrantExtendTest {

    private static final long NOW = Timestamp.valueOf("2026-12-24 12:00:00").getTime();

    @Test
    void activeSubscriptionIsExtendedFromItsEnd() {
        assertEquals(Timestamp.valueOf("2027-03-10 08:00:00"),
            SubscriptionsRepository.extend(Timestamp.valueOf("2027-01-10 08:00:00"), NOW, 2));
    }

    @Test
    void expiredOrMissingSubscriptionStartsNow() {
        Timestamp expected = Timestamp.valueOf("2027-01-24 12:00:00");
        assertEquals(expected, SubscriptionsRepository.extend(Timestamp.valueOf("2026-01-01 00:00:00"), NOW, 1));
        assertEquals(expected, SubscriptionsRepository.extend(null, NOW, 1));
    }
}
