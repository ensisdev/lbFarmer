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
    public static final int MAX_NAME_LENGTH = 32;

    private final UUID id;
    private final UUID ownerId;
    private final Instant createdAt;
    private final Map<UUID, FarmerUser> users = new HashMap<>();
    private final Map<String, Long> stock = new HashMap<>();
    private final Set<String> enabledModules = new HashSet<>();
    private final ProductionWindow production = new ProductionWindow();
    private final AtomicBoolean dirty = new AtomicBoolean();
    private volatile long lastFullNotifiedAt;
    private UUID worldId;
    private String worldName;
    private String regionId;
    private double x, y, z;
    private String name = "";
    private double totalEarned;
    private long itemsSold;
    private FarmerLevel level;
    private boolean collecting;
    private double storedXp;
    private String entityType = "VILLAGER";
    private boolean baby;
    private String profession = "FARMER";
    private boolean glowing;
    private String glowColor = "BLUE";
    private final Map<String, Integer> productLevels = new HashMap<>();
    private final java.util.List<FarmerLog> logs = new java.util.ArrayList<>();
    private final Map<String, java.util.Set<String>> rankPermissions = new HashMap<>();
    private final Map<String, String> moduleAttributes = new HashMap<>();
    /** Running sum of {@link #stock} values; kept consistent by every mutation path so {@link #totalAmount()} is O(1). */
    private long totalStored;

    public Farmer(UUID id, UUID ownerId, UUID worldId, String worldName, String regionId,
                  double x, double y, double z, FarmerLevel level, boolean collecting, Instant createdAt) {
        this.id = Objects.requireNonNull(id); this.ownerId = Objects.requireNonNull(ownerId);
        this.worldId = Objects.requireNonNull(worldId); this.worldName = Objects.requireNonNullElse(worldName, "");
        this.regionId = Objects.requireNonNullElse(regionId, ""); this.x=x; this.y=y; this.z=z;
        this.level = Objects.requireNonNull(level); this.collecting=collecting;
        this.createdAt = Objects.requireNonNullElse(createdAt, Instant.now());
        dirty.set(true);
    }

    public UUID getId(){return id;} public UUID getOwnerId(){return ownerId;}
    public synchronized UUID getWorldId(){return worldId;}
    public synchronized String getWorldName(){return worldName;} public synchronized String getRegionId(){return regionId;}
    public synchronized double getX(){return x;} public synchronized double getY(){return y;} public synchronized double getZ(){return z;}
    public synchronized FarmerLevel getLevel(){return level;} public Instant getCreatedAt(){return createdAt;}
    public synchronized boolean isCollecting(){return collecting;}
    public synchronized void setCollecting(boolean value){if(collecting!=value){collecting=value;dirty.set(true);}}
    public synchronized void setLevel(FarmerLevel value){level=Objects.requireNonNull(value);dirty.set(true);}
    /** Moves the farmer to a new location/world/region. */
    public synchronized void relocate(UUID newWorldId,String newWorldName,String newRegionId,double newX,double newY,double newZ){
        this.worldId=Objects.requireNonNull(newWorldId);this.worldName=Objects.requireNonNullElse(newWorldName,"");
        this.regionId=Objects.requireNonNullElse(newRegionId,"");this.x=newX;this.y=newY;this.z=newZ;dirty.set(true);}
    public synchronized String getName(){return name;}
    public synchronized void setName(String value){String v=value==null?"":value.trim();if(v.length()>MAX_NAME_LENGTH)v=v.substring(0,MAX_NAME_LENGTH);if(!v.equals(name)){name=v;dirty.set(true);}}
    public synchronized double getTotalEarned(){return totalEarned;}
    public synchronized long getItemsSold(){return itemsSold;}
    public synchronized void recordSale(long items,double earned){if(items>0)itemsSold+=items;if(earned>0)totalEarned+=earned;if(items>0||earned>0)dirty.set(true);}
    public synchronized Map<UUID,FarmerUser> getUsers(){return Map.copyOf(users);}
    public synchronized Map<String,Long> getStock(){return Map.copyOf(stock);}
    public synchronized void setUser(UUID player, FarmerRole role){Objects.requireNonNull(player,"player");Objects.requireNonNull(role,"role");if(player.equals(ownerId)){if(role!=FarmerRole.OWNER) throw new IllegalArgumentException("owner role cannot change");return;}users.put(player,new FarmerUser(player,role));dirty.set(true);}
    public synchronized void removeUser(UUID player){if(player.equals(ownerId)) throw new IllegalArgumentException("owner cannot be removed");users.remove(player);dirty.set(true);}
    public synchronized FarmerRole roleOf(UUID player){if(player.equals(ownerId))return FarmerRole.OWNER;FarmerUser user=users.get(player);return user==null?null:user.role();}
    public synchronized long amount(String key){return stock.getOrDefault(normalize(key),0L);}
    public synchronized long totalAmount(){return totalStored;}
    public synchronized long addStock(String key,long amount){if(amount<0)throw new IllegalArgumentException("amount");long room=Math.max(0,level.capacity()-totalStored);long added=Math.min(room,amount);if(added>0){String k=normalize(key);stock.put(k,Math.addExact(stock.getOrDefault(k,0L),added));totalStored=saturatingAdd(totalStored,added);production.record(added,System.currentTimeMillis());dirty.set(true);}return added;}
    /** Rolling 60-minute production window; callers must synchronize on this farmer. */
    public synchronized ProductionWindow production(){return production;}
    public synchronized long removeStock(String key,long amount){if(amount<0)throw new IllegalArgumentException("amount");String k=normalize(key);long removed=Math.min(stock.getOrDefault(k,0L),amount);long left=stock.getOrDefault(k,0L)-removed;if(left==0)stock.remove(k);else stock.put(k,left);if(removed>0){totalStored=Math.max(0,totalStored-removed);dirty.set(true);}return removed;}
    /** Atomically removes only the requested quantities, returning the exact removed snapshot. */
    public synchronized Map<String,Long> takeStock(Map<String,Long> requested){Map<String,Long> taken=new HashMap<>();requested.forEach((key,value)->{if(value!=null&&value>0){String k=normalize(key);long amount=Math.min(stock.getOrDefault(k,0L),value);if(amount>0){long left=stock.get(k)-amount;if(left==0)stock.remove(k);else stock.put(k,left);taken.put(k,amount);}}});if(!taken.isEmpty()){long sum=0;for(long v:taken.values())sum=saturatingAdd(sum,v);totalStored=Math.max(0,totalStored-sum);dirty.set(true);}return Map.copyOf(taken);}
    /** Restores a prior transaction snapshot without applying capacity limits. */
    public synchronized void restoreStock(Map<String,Long> values){long sum=0;for(Map.Entry<String,Long> e:values.entrySet()){String key=e.getKey();Long value=e.getValue();if(key==null||value==null||value<=0)continue;long old=stock.getOrDefault(normalize(key),0L);stock.put(normalize(key),Math.addExact(old,value));sum=saturatingAdd(sum,value);}if(sum>0){totalStored=saturatingAdd(totalStored,sum);dirty.set(true);}}
    public synchronized double fullnessPercent(){long cap=level.capacity();return cap<=0?(totalAmount()>0?100:0):Math.min(100,Math.max(0,totalAmount()*100.0/cap));}
    public boolean isDirty(){return dirty.get();} public void markDirty(){dirty.set(true);} public boolean clearDirty(){return dirty.getAndSet(false);}
    public synchronized void restoreUser(UUID player,FarmerRole role){users.put(player,new FarmerUser(player,role));}
    public synchronized void restoreStock(String key,long amount){if(key!=null&&amount>0){String k=normalize(key);long old=stock.getOrDefault(k,0L);stock.put(k,amount);totalStored=saturatingAdd(totalStored- old,amount);if(totalStored<0)totalStored=0;}}
    public synchronized void restoreModule(String id){if(id!=null&&!id.isBlank())enabledModules.add(id.trim().toLowerCase(java.util.Locale.ROOT));}
    public synchronized void restoreName(String value){if(value!=null){String v=value.trim();if(v.length()>MAX_NAME_LENGTH)v=v.substring(0,MAX_NAME_LENGTH);name=v;}}
    public synchronized void restoreStats(double earned,long sold){totalEarned=earned;itemsSold=sold;}
    public synchronized void restoreProduction(long anchorMinute,long[] buckets){production.restore(anchorMinute,buckets);}
    public synchronized Set<String> getEnabledModules(){return Set.copyOf(enabledModules);}
    public synchronized boolean hasModule(String id){return id!=null&&enabledModules.contains(id.trim().toLowerCase(java.util.Locale.ROOT));}
    public synchronized void setModule(String id,boolean enabled){String key=Objects.requireNonNull(id).trim().toLowerCase(java.util.Locale.ROOT);if(enabled)enabledModules.add(key);else enabledModules.remove(key);dirty.set(true);}
    public long getLastFullNotifiedAt(){return lastFullNotifiedAt;}
    public void setLastFullNotifiedAt(long timestamp){this.lastFullNotifiedAt=timestamp;}
    public synchronized double getStoredXp(){return storedXp;}
    public synchronized void addStoredXp(double amount){if(amount>0){storedXp+=amount;dirty.set(true);}}
    public synchronized double takeStoredXp(double amount){double taken=Math.min(storedXp,Math.max(0,amount));storedXp-=taken;if(taken>0)dirty.set(true);return taken;}
    public synchronized String getEntityType(){return entityType;}
    public synchronized void setEntityType(String v){entityType=(v==null||v.isBlank())?"VILLAGER":v.trim().toUpperCase(java.util.Locale.ROOT);dirty.set(true);}
    public synchronized boolean isBaby(){return baby;}
    public synchronized void setBaby(boolean v){baby=v;dirty.set(true);}
    public synchronized String getProfession(){return profession;}
    public synchronized void setProfession(String v){profession=(v==null||v.isBlank())?"FARMER":v.trim().toUpperCase(java.util.Locale.ROOT);dirty.set(true);}
    public synchronized boolean isGlowing(){return glowing;}
    public synchronized void setGlowing(boolean v){glowing=v;dirty.set(true);}
    public synchronized String getGlowColor(){return glowColor;}
    public synchronized void setGlowColor(String v){glowColor=(v==null||v.isBlank())?"BLUE":v.trim().toUpperCase(java.util.Locale.ROOT);dirty.set(true);}
    public synchronized int productLevel(String key){return productLevels.getOrDefault(key==null?"":key.trim().toLowerCase(java.util.Locale.ROOT),0);}
    public synchronized void setProductLevel(String key,int lvl){String k=key==null?"":key.trim().toLowerCase(java.util.Locale.ROOT);if(k.isEmpty())return;if(lvl<=0)productLevels.remove(k);else productLevels.put(k,lvl);dirty.set(true);}
    public synchronized Map<String,Integer> getProductLevels(){return Map.copyOf(productLevels);}
    public synchronized void restoreProductLevel(String key,int lvl){if(key!=null&&lvl>0)productLevels.put(key.trim().toLowerCase(java.util.Locale.ROOT),lvl);}
    public synchronized void restoreXp(double v){storedXp=Math.max(0,v);}
    public synchronized void restoreAppearance(String entity,boolean babyV,String prof,boolean glow,String color){entityType=entity==null?"VILLAGER":entity;baby=babyV;profession=prof==null?"FARMER":prof;glowing=glow;glowColor=color==null?"BLUE":color;}
    public synchronized void addLog(FarmerLog log){if(log==null)return;logs.add(log);dirty.set(true);}
    public synchronized java.util.List<FarmerLog> getLogs(){return java.util.List.copyOf(logs);}
    public synchronized void pruneLogs(int keepNewest){if(keepNewest<0)return;while(logs.size()>keepNewest){logs.remove(0);dirty.set(true);}}
    public synchronized void restoreLog(FarmerLog log){if(log!=null)logs.add(log);}
    public synchronized Map<String,java.util.Set<String>> getRankPermissions(){Map<String,java.util.Set<String>> out=new HashMap<>();rankPermissions.forEach((k,v)->out.put(k,Set.copyOf(v)));return Map.copyOf(out);}
    public synchronized String getModuleAttribute(String module,String key){
        if(module==null||key==null)return null;
        return moduleAttributes.get(module.trim().toLowerCase(java.util.Locale.ROOT)+"."+key.trim());
    }
    public synchronized void setModuleAttribute(String module,String key,String value){
        if(module==null||key==null)return;
        String k=module.trim().toLowerCase(java.util.Locale.ROOT)+"."+key.trim();
        if(value==null)moduleAttributes.remove(k);else moduleAttributes.put(k,value);
        dirty.set(true);
    }
    public synchronized Map<String,String> getModuleAttributes(){return Map.copyOf(moduleAttributes);}
    public synchronized void restoreModuleAttribute(String module,String key,String value){
        if(module!=null&&key!=null&&value!=null)moduleAttributes.put(module+"."+key,value);
    }
    public synchronized void setRankPermission(String rank,String permission,boolean value){if(rank==null||permission==null)return;String r=rank.trim().toLowerCase(java.util.Locale.ROOT);String p=permission.trim().toUpperCase(java.util.Locale.ROOT);rankPermissions.computeIfAbsent(r,k->new HashSet<>());if(value)rankPermissions.get(r).add(p);else rankPermissions.get(r).remove(p);dirty.set(true);}
    public synchronized void restoreRankPermission(String rank,java.util.Set<String> perms){if(rank!=null&&perms!=null)rankPermissions.put(rank,new HashSet<>(perms));}
    private static String normalize(String key){String result=Objects.requireNonNull(key).trim().toLowerCase(java.util.Locale.ROOT);if(result.isEmpty())throw new IllegalArgumentException("empty item key");return result;}
    private static long saturatingAdd(long a,long b){long r=a+b;if(((a^b)>=0)&&((a^r)<0))return a<0?Long.MIN_VALUE:Long.MAX_VALUE;return r;}
}
