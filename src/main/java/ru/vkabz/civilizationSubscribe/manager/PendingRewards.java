package ru.vkabz.civilizationSubscribe.manager;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Награды, уже отмеченные в БД, но ещё не выданные. Значение — снятие отметки.
 * Каждую забирает ровно один вызов: выдача или выключение плагина.
 */
public final class PendingRewards {
    private final Map<String, Runnable> pending = new ConcurrentHashMap<>();

    public void put(String subscriptionId, Runnable revert) {
        pending.put(subscriptionId, revert);
    }

    /** @return снятие отметки или null, если награду уже забрал другой поток. */
    public Runnable take(String subscriptionId) {
        return pending.remove(subscriptionId);
    }

    public List<Runnable> drain() {
        List<Runnable> taken = new ArrayList<>();
        for (String id : pending.keySet()) {
            Runnable revert = take(id);
            if (revert != null) {
                taken.add(revert);
            }
        }
        return taken;
    }
}
