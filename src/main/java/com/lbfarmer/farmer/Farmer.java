package com.lbfarmer.farmer;

import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

/** Thread-safe core farmer aggregate. Bukkit objects are deliberately not stored. */
public final class Farmer {
    private final UUID id;
    private final UUID ownerId;
    private final UUID worldId;
    private final String worldName;
    private final String regionId;
    private final double x, y, z;
    private final Instant createdAt;
    private final Map<UUID, FarmerUser> users = new HashMap<>();
    private final Map<String, Long> stock = new HashMap<>();
    private final Set<String> enabledModules = new HashSet<>();
    private final AtomicBoolean dirty = new AtomicBoolean();
    private volatile long lastFullNotifiedAt;
    private FarmerLevel level;
    private boolean collecting;

    public Farmer(UUID id, UUID ownerId, UUID worldId, String worldName, String regionId,
                  double x, double y, double z, FarmerLevel level, boolean collecting, Instant createdAt) {
        this.id = Objects.requireNonNull(id); this.ownerId = Objects.requireNonNull(ownerId);
        this.worldId = Objects.requireNonNull(worldId); this.worldName = Objects.requireNonNullElse(worldName, "");
        this.regionId = Objects.requireNonNullElse(regionId, ""); this.x=x; this.y=y; this.z=z;
        this.level = Objects.requireNonNull(level); this.collecting=collecting;
        this.createdAt = Objects.requireNonNullElse(createdAt, Instant.now());
        users.put(ownerId, new FarmerUser(ownerId, FarmerRole.OWNER));
    }

    public UUID getId(){return id;} public UUID getOwnerId(){return ownerId;} public UUID getWorldId(){return worldId;}
    public String getWorldName(){return worldName;} public String getRegionId(){return regionId;}
    public double getX(){return x;} public double getY(){return y;} public double getZ(){return z;}
    public synchronized FarmerLevel getLevel(){return level;} public Instant getCreatedAt(){return createdAt;}
    public synchronized boolean isCollecting(){return collecting;}
    public synchronized void setCollecting(boolean value){if(collecting!=value){collecting=value;dirty.set(true);}}
    public synchronized void setLevel(FarmerLevel value){level=Objects.requireNonNull(value);dirty.set(true);}
    public synchronized Map<UUID,FarmerUser> getUsers(){return Map.copyOf(users);}
    public synchronized Map<String,Long> getStock(){return Map.copyOf(stock);}
    public synchronized void setUser(UUID player, FarmerRole role){if(player.equals(ownerId)&&role!=FarmerRole.OWNER) throw new IllegalArgumentException("owner role cannot change"); users.put(player,new FarmerUser(player,role));dirty.set(true);}
    public synchronized void removeUser(UUID player){if(player.equals(ownerId)) throw new IllegalArgumentException("owner cannot be removed");users.remove(player);dirty.set(true);}
    public synchronized FarmerRole roleOf(UUID player){FarmerUser user=users.get(player);return user==null?null:user.role();}
    public synchronized long amount(String key){return stock.getOrDefault(normalize(key),0L);}
    public synchronized long totalAmount(){long total=0;for(long value:stock.values()){if(Long.MAX_VALUE-total<value)return Long.MAX_VALUE;total+=value;}return total;}
    public synchronized long addStock(String key,long amount){if(amount<0)throw new IllegalArgumentException("amount");long room=Math.max(0,level.capacity()-totalAmount());long added=Math.min(room,amount);if(added>0){String k=normalize(key);stock.put(k,Math.addExact(stock.getOrDefault(k,0L),added));dirty.set(true);}return added;}
    public synchronized long removeStock(String key,long amount){if(amount<0)throw new IllegalArgumentException("amount");String k=normalize(key);long removed=Math.min(stock.getOrDefault(k,0L),amount);long left=stock.getOrDefault(k,0L)-removed;if(left==0)stock.remove(k);else stock.put(k,left);if(removed>0)dirty.set(true);return removed;}
    /** Atomically removes only the requested quantities, returning the exact removed snapshot. */
    public synchronized Map<String,Long> takeStock(Map<String,Long> requested){Map<String,Long> taken=new HashMap<>();requested.forEach((key,value)->{if(value!=null&&value>0){String k=normalize(key);long amount=Math.min(stock.getOrDefault(k,0L),value);if(amount>0){long left=stock.get(k)-amount;if(left==0)stock.remove(k);else stock.put(k,left);taken.put(k,amount);}}});if(!taken.isEmpty())dirty.set(true);return Map.copyOf(taken);}
    /** Restores a prior transaction snapshot without applying capacity limits. */
    public synchronized void restoreStock(Map<String,Long> values){values.forEach((key,value)->{if(value!=null&&value>0)stock.merge(normalize(key),value,Math::addExact);});if(!values.isEmpty())dirty.set(true);}
    public synchronized double fullnessPercent(){long cap=level.capacity();return cap<=0?(totalAmount()>0?100:0):Math.min(100,Math.max(0,totalAmount()*100.0/cap));}
    public boolean isDirty(){return dirty.get();} public void markDirty(){dirty.set(true);} public boolean clearDirty(){return dirty.getAndSet(false);}
    public synchronized void restoreUser(UUID player,FarmerRole role){users.put(player,new FarmerUser(player,role));}
    public synchronized void restoreStock(String key,long amount){if(amount>0)stock.put(normalize(key),amount);}
    public synchronized void restoreModule(String id){if(id!=null&&!id.isBlank())enabledModules.add(id.trim().toLowerCase(java.util.Locale.ROOT));}
    public synchronized Set<String> getEnabledModules(){return Set.copyOf(enabledModules);}
    public synchronized boolean hasModule(String id){return id!=null&&enabledModules.contains(id.trim().toLowerCase(java.util.Locale.ROOT));}
    public synchronized void setModule(String id,boolean enabled){String key=Objects.requireNonNull(id).trim().toLowerCase(java.util.Locale.ROOT);if(enabled)enabledModules.add(key);else enabledModules.remove(key);dirty.set(true);}
    public long getLastFullNotifiedAt(){return lastFullNotifiedAt;}
    public void setLastFullNotifiedAt(long timestamp){this.lastFullNotifiedAt=timestamp;}
    private static String normalize(String key){String result=Objects.requireNonNull(key).trim().toLowerCase(java.util.Locale.ROOT);if(result.isEmpty())throw new IllegalArgumentException("empty item key");return result;}
}
