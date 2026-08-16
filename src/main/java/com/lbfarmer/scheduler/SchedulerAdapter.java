package com.lbfarmer.scheduler;

import org.bukkit.Location;
import org.bukkit.entity.Entity;

/** Abstracts Paper/Folia task ownership and cancellation. */
public interface SchedulerAdapter extends AutoCloseable {
    interface Task { void cancel(); boolean cancelled(); }
    Task run(Runnable task); Task runLater(Runnable task,long delayTicks); Task runAsync(Runnable task);

    Task runAsyncRepeating(Runnable task,long delayTicks,long periodTicks);
    Task runAt(Location location,Runnable task); Task runFor(Entity entity,Runnable task);
    @Override void close();
}
