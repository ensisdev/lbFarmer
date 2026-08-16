package com.lbfarmer.gui.framework;

import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import java.time.Duration;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/** Thread-safe click throttling and recoverable transaction locks. */
public final class ClickGuard implements AutoCloseable {
    private final ConcurrentMap<Key,Long> cooldowns=new ConcurrentHashMap<>();
    private final ConcurrentMap<Key,Long> locks=new ConcurrentHashMap<>();
    private final long defaultCooldownNanos,lockTimeoutNanos;
    public ClickGuard(){this(Duration.ofMillis(350),Duration.ofSeconds(15));}
    public ClickGuard(Duration cooldown,Duration lockTimeout){defaultCooldownNanos=positive(cooldown,"cooldown");lockTimeoutNanos=positive(lockTimeout,"lockTimeout");}
    private static long positive(Duration value,String name){Objects.requireNonNull(value,name);long n=value.toNanos();if(n<=0)throw new IllegalArgumentException(name);return n;}
    public boolean allow(UUID player,String action){return allow(player,action,defaultCooldownNanos);}
    public boolean allow(UUID player,String action,Duration cooldown){return allow(player,action,positive(cooldown,"cooldown"));}
    private boolean allow(UUID player,String action,long duration){long now=System.nanoTime();Key key=new Key(player,action);Long previous=cooldowns.put(key,now+duration);if(previous!=null&&previous>now){cooldowns.put(key,previous);return false;}return true;}
    public boolean acquire(UUID player,String action){long now=System.nanoTime();Key key=new Key(player,action);final boolean[] acquired={false};locks.compute(key,(k,until)->{if(until==null||until<=now){acquired[0]=true;return now+lockTimeoutNanos;}return until;});return acquired[0];}
    public void release(UUID player,String action){locks.remove(new Key(player,action));}
    public boolean isLocked(UUID player,String action){long now=System.nanoTime();Key key=new Key(player,action);Long until=locks.get(key);if(until!=null&&until<=now){locks.remove(key,until);return false;}return until!=null;}
    public void cleanup(UUID player){cooldowns.keySet().removeIf(k->k.player.equals(player));locks.keySet().removeIf(k->k.player.equals(player));}
    public void cleanupCooldowns(UUID player){cooldowns.keySet().removeIf(k->k.player.equals(player));}
    public boolean isUnsafe(InventoryClickEvent event){ClickType click=event.getClick();InventoryAction action=event.getAction();return click.isShiftClick()||click==ClickType.NUMBER_KEY||click==ClickType.DOUBLE_CLICK||click==ClickType.SWAP_OFFHAND||click==ClickType.MIDDLE||action==InventoryAction.HOTBAR_SWAP||action==InventoryAction.HOTBAR_MOVE_AND_READD||action==InventoryAction.COLLECT_TO_CURSOR||action==InventoryAction.MOVE_TO_OTHER_INVENTORY||action==InventoryAction.UNKNOWN;}
    @Override public void close(){cooldowns.clear();locks.clear();}
    private record Key(UUID player,String action){private Key{Objects.requireNonNull(player);action=Objects.requireNonNull(action).trim().toLowerCase(java.util.Locale.ROOT);if(action.isEmpty())throw new IllegalArgumentException("action");}}
}
