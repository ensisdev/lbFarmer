package com.lbfarmer.scheduler;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.java.JavaPlugin;
import java.lang.reflect.Method;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/** Reflection-based Folia adapter, avoiding a hard Folia API linkage. */
public final class FoliaSchedulerAdapter implements SchedulerAdapter {
    private final JavaPlugin plugin; private final Set<Object> tasks=ConcurrentHashMap.newKeySet();
    public FoliaSchedulerAdapter(JavaPlugin plugin){this.plugin=plugin;}
    public static boolean isFolia(){try{Class.forName("io.papermc.paper.threadedregions.RegionizedServer");return true;}catch(ClassNotFoundException e){return false;}}
    public Task run(Runnable r){return invoke(plugin.getServer(),"getGlobalRegionScheduler","execute",new Class[]{org.bukkit.plugin.Plugin.class,Runnable.class},plugin,r);}
    public Task runLater(Runnable r,long ticks){return delayed(r,ticks,false);}
    public Task runAsync(Runnable r){return invoke(plugin.getServer(),"getAsyncScheduler","runNow",new Class[]{org.bukkit.plugin.Plugin.class,java.util.function.Consumer.class},plugin,(java.util.function.Consumer<Object>)t->{tasks.add(t);r.run();});}
    public Task runAsyncRepeating(Runnable r,long delay,long period){Object scheduler=get(plugin.getServer(),"getAsyncScheduler");return invokeDirect(scheduler,"runAtFixedRate",new Class[]{org.bukkit.plugin.Plugin.class,java.util.function.Consumer.class,long.class,long.class,TimeUnit.class},plugin,(java.util.function.Consumer<Object>)t->{tasks.add(t);r.run();},Math.max(1,delay)*50,Math.max(1,period)*50,TimeUnit.MILLISECONDS);}
    public Task runAt(Location l,Runnable r){Object scheduler=get(plugin.getServer(),"getRegionScheduler");return invokeDirect(scheduler,"execute",new Class[]{org.bukkit.plugin.Plugin.class,org.bukkit.Location.class,Runnable.class},plugin,l,r);}
    public Task runFor(Entity e,Runnable r){Object scheduler=get(e,"getScheduler");return invokeDirect(scheduler,"run",new Class[]{org.bukkit.plugin.Plugin.class,java.util.function.Consumer.class,Runnable.class},plugin,(java.util.function.Consumer<Object>)t->{tasks.add(t);r.run();},null);}
    private Task delayed(Runnable r,long ticks,boolean async){Object scheduler=get(plugin.getServer(),async?"getAsyncScheduler":"getGlobalRegionScheduler");String method=async?"runDelayed":"runDelayed";if(async)return invokeDirect(scheduler,method,new Class[]{org.bukkit.plugin.Plugin.class,java.util.function.Consumer.class,long.class,TimeUnit.class},plugin,(java.util.function.Consumer<Object>)t->{tasks.add(t);r.run();},ticks*50,TimeUnit.MILLISECONDS);return invokeDirect(scheduler,method,new Class[]{org.bukkit.plugin.Plugin.class,java.util.function.Consumer.class,long.class},plugin,(java.util.function.Consumer<Object>)t->{tasks.add(t);r.run();},Math.max(1,ticks));}
    private Task invoke(Object owner,String getter,String method,Class<?>[] types,Object...args){return invokeDirect(get(owner,getter),method,types,args);}
    private static Object get(Object owner,String method){try{return owner.getClass().getMethod(method).invoke(owner);}catch(Exception e){throw new IllegalStateException("Folia scheduler unavailable",e);}}
    private Task invokeDirect(Object owner,String method,Class<?>[] types,Object...args){try{Object result=owner.getClass().getMethod(method,types).invoke(owner,args);if(result!=null)tasks.add(result);return handle(result);}catch(Exception e){throw new IllegalStateException("Cannot invoke Folia scheduler "+method,e);}}
    private Task handle(Object task){return new Task(){public void cancel(){if(task!=null)try{task.getClass().getMethod("cancel").invoke(task);}catch(Exception ignored){}tasks.remove(task);}public boolean cancelled(){if(task==null)return false;try{return (boolean)task.getClass().getMethod("isCancelled").invoke(task);}catch(Exception e){return false;}}};}
    public void close(){for(Object task:tasks)handle(task).cancel();tasks.clear();}
}
