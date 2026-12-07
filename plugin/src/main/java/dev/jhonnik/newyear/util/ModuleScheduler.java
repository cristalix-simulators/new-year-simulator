package dev.jhonnik.newyear.util;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;

/**
 * Main thread tasks of the module. Every task started here is cancelled by {@link #cancelAll()}, so nothing outlives
 * the module. One time tasks forget themselves once they ran.
 */
public final class ModuleScheduler {

    private final Plugin plugin;
    private final Map<Integer, BukkitTask> tasks = new HashMap<>();

    public ModuleScheduler(Plugin plugin) {
        this.plugin = plugin;
    }

    public BukkitTask repeat(Runnable task, long delay, long period) {
        return track(Bukkit.getScheduler().runTaskTimer(plugin, task, delay, period));
    }

    public BukkitTask later(Runnable task, long delay) {
        // Scheduled under the lock, so a task that runs at once still finds itself tracked and removes itself.
        synchronized (tasks) {
            return track(once(task).runTaskLater(plugin, delay));
        }
    }

    /**
     * Runs the task on the main thread on the next tick. Safe to call from any thread, such as a config reload.
     */
    public void run(Runnable task) {
        synchronized (tasks) {
            track(once(task).runTask(plugin));
        }
    }

    public void cancel(BukkitTask task) {
        if (task != null) {
            task.cancel();
            synchronized (tasks) {
                tasks.remove(task.getTaskId());
            }
        }
    }

    public void cancelAll() {
        synchronized (tasks) {
            tasks.values().forEach(BukkitTask::cancel);
            tasks.clear();
        }
    }

    private BukkitTask track(BukkitTask task) {
        synchronized (tasks) {
            tasks.put(task.getTaskId(), task);
        }
        return task;
    }

    private BukkitRunnable once(Runnable action) {
        return new BukkitRunnable() {
            @Override
            public void run() {
                synchronized (tasks) {
                    tasks.remove(getTaskId());
                }
                action.run();
            }
        };
    }
}
