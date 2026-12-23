package ru.vkabz.civilizationSubscribe.manager;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PendingRewardsTest {

    /** Выдача и выключение плагина одновременно: награду забирает кто-то один. */
    @Test
    void rewardIsPaidOrRevertedOnce() throws Exception {
        int threads = 16;
        PendingRewards pending = new PendingRewards();
        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            for (int round = 0; round < 1000; round++) {
                String id = "sub" + round;
                pending.put(id, () -> { });
                CountDownLatch start = new CountDownLatch(1);
                AtomicInteger taken = new AtomicInteger();
                List<CompletableFuture<Void>> all = new ArrayList<>();
                for (int i = 0; i < threads; i++) {
                    boolean payout = i % 2 == 0;
                    all.add(CompletableFuture.runAsync(() -> {
                        try {
                            start.await();
                        } catch (InterruptedException e) {
                            throw new IllegalStateException(e);
                        }
                        if (payout) {
                            if (pending.take(id) != null) taken.incrementAndGet();
                        } else {
                            taken.addAndGet(pending.drain().size());
                        }
                    }, pool));
                }
                start.countDown();
                CompletableFuture.allOf(all.toArray(CompletableFuture[]::new)).join();
                assertEquals(1, taken.get());
            }
        }
    }
}
