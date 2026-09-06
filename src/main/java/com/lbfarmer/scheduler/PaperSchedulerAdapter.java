package com.lbfarmer.scheduler;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

/** Standard Bukkit/Paper scheduler implementation. */
public final class PaperSchedulerAdapter implements SchedulerAdapter {
    private final JavaPlugin plugin;
    public PaperSchedulerAdapter(JavaPlugin plugin){this.plugin=plugin;}
    public Task run(Runnable r){return wrap(plugin.getServer().getScheduler().runTask(plugin,r));}
    public Task runLater(Runnable r,long d){return wrap(plugin.getServer().getScheduler().runTaskLater(plugin,r,Math.max(0,d)));}
    public Task runAsync(Runnable r){return wrap(plugin.getServer().getScheduler().runTaskAsynchronously(plugin,r));}
    public Task runAsyncRepeating(Runnable r,long d,long p){return wrap(plugin.getServer().getScheduler().runTaskTimerAsynchronously(plugin,r,Math.max(0,d),Math.max(1,p)));}
    public Task runAt(Location ignored,Runnable r){return run(r);} public Task runFor(Entity ignored,Runnable r){return run(r);}
    private Task wrap(BukkitTask task){return new Task(){public void cancel(){task.cancel();}public boolean cancelled(){return task.isCancelled();}};}
    public void close(){try{plugin.getServer().getScheduler().cancelTasks(plugin);}catch(Exception ignored){}}
}
