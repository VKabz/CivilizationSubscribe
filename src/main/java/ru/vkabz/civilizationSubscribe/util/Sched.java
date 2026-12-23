package ru.vkabz.civilizationSubscribe.util;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Единая точка планирования задач: один и тот же jar работает на Paper/Leaf и на Folia/Canvas.
 * На Paper/Leaf все синхронные варианты исполняются в основном потоке, на Folia/Canvas — в потоке региона-владельца.
 * Задержки и периоды — в тиках; значения меньше 1 поднимаются до 1 (Folia не принимает ноль).
 */
public final class Sched {

    private static final boolean REGIONIZED = detect();

    private Sched() {
    }

    private static boolean detect() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    /** true — ядро с потоками по регионам (Folia, Canvas). Только для возможностей, которых там нет. */
    public static boolean regionized() {
        return REGIONIZED;
    }

    // --- Глобальный регион: время, погода, геймрулы, консольные команды, общие таймеры без доступа к миру и игрокам ---

    public static ScheduledTask global(Plugin plugin, Runnable task) {
        return Bukkit.getGlobalRegionScheduler().run(plugin, t -> task.run());
    }

    public static ScheduledTask globalLater(Plugin plugin, long delay, Runnable task) {
        return Bukkit.getGlobalRegionScheduler().runDelayed(plugin, t -> task.run(), ticks(delay));
    }

    public static ScheduledTask globalTimer(Plugin plugin, long delay, long period, Consumer<ScheduledTask> task) {
        return Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task, ticks(delay), ticks(period));
    }

    // --- Регион по координатам: блоки, контейнеры, спавн сущностей, предметы на земле ---

    public static ScheduledTask at(Plugin plugin, Location where, Runnable task) {
        return Bukkit.getRegionScheduler().run(plugin, where, t -> task.run());
    }

    public static ScheduledTask atLater(Plugin plugin, Location where, long delay, Runnable task) {
        return Bukkit.getRegionScheduler().runDelayed(plugin, where, t -> task.run(), ticks(delay));
    }

    public static ScheduledTask atTimer(Plugin plugin, Location where, long delay, long period, Consumer<ScheduledTask> task) {
        return Bukkit.getRegionScheduler().runAtFixedRate(plugin, where, task, ticks(delay), ticks(period));
    }

    public static ScheduledTask atChunk(Plugin plugin, World world, int chunkX, int chunkZ, Runnable task) {
        return Bukkit.getRegionScheduler().run(plugin, world, chunkX, chunkZ, t -> task.run());
    }

    /** Сразу, если текущий поток уже владеет точкой, иначе — задачей в её регионе. */
    public static void ensureAt(Plugin plugin, Location where, Runnable task) {
        if (Bukkit.isOwnedByCurrentRegion(where)) {
            task.run();
        } else {
            at(plugin, where, task);
        }
    }

    // --- Сущность или игрок: инвентарь, здоровье, эффекты, открытие меню. Задача следует за сущностью между регионами ---

    /** @return null, если сущности уже нет (игрок вышел, моб удалён) — задача не выполнится. */
    public static ScheduledTask entity(Plugin plugin, Entity entity, Runnable task) {
        return entity.getScheduler().run(plugin, t -> task.run(), null);
    }

    /** gone выполнится вместо task, если сущность исчезла: здесь возвращают деньги и предметы, а не теряют их. */
    public static ScheduledTask entity(Plugin plugin, Entity entity, Runnable task, Runnable gone) {
        ScheduledTask scheduled = entity.getScheduler().run(plugin, t -> task.run(), gone);
        if (scheduled == null && gone != null) {
            gone.run();
        }
        return scheduled;
    }

    public static ScheduledTask entityLater(Plugin plugin, Entity entity, long delay, Runnable task) {
        return entity.getScheduler().runDelayed(plugin, t -> task.run(), null, ticks(delay));
    }

    /** Таймер сам прекращается, когда сущность исчезла: проверка isOnline() ради отмены не нужна. */
    public static ScheduledTask entityTimer(Plugin plugin, Entity entity, long delay, long period, Consumer<ScheduledTask> task) {
        return entity.getScheduler().runAtFixedRate(plugin, task, null, ticks(delay), ticks(period));
    }

    /** Сразу, если текущий поток уже владеет сущностью, иначе — задачей в её регионе. */
    public static void ensureEntity(Plugin plugin, Entity entity, Runnable task) {
        if (Bukkit.isOwnedByCurrentRegion(entity)) {
            task.run();
        } else {
            entity(plugin, entity, task);
        }
    }

    // --- Вне тика: БД, сеть, файлы ---

    public static ScheduledTask async(Plugin plugin, Runnable task) {
        return Bukkit.getAsyncScheduler().runNow(plugin, t -> task.run());
    }

    public static ScheduledTask asyncLater(Plugin plugin, long delay, Runnable task) {
        return Bukkit.getAsyncScheduler().runDelayed(plugin, t -> task.run(), ticks(delay) * 50L, TimeUnit.MILLISECONDS);
    }

    public static ScheduledTask asyncTimer(Plugin plugin, long delay, long period, Consumer<ScheduledTask> task) {
        return Bukkit.getAsyncScheduler().runAtFixedRate(plugin, task, ticks(delay) * 50L, ticks(period) * 50L, TimeUnit.MILLISECONDS);
    }

    // --- Прочее ---

    /** Синхронный teleport() на Folia бросает исключение; этот вариант работает на обоих ядрах. */
    public static CompletableFuture<Boolean> teleport(Entity entity, Location to) {
        return entity.teleportAsync(to);
    }

    public static void cancel(ScheduledTask task) {
        if (task != null) {
            task.cancel();
        }
    }

    /** Для onDisable. Задачи регионов и сущностей ядро само не запускает после отключения плагина. */
    public static void cancelAll(Plugin plugin) {
        Bukkit.getGlobalRegionScheduler().cancelTasks(plugin);
        Bukkit.getAsyncScheduler().cancelTasks(plugin);
    }

    private static long ticks(long value) {
        return Math.max(1L, value);
    }
}
