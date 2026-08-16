package com.lbfarmer.notify;

import com.lbfarmer.config.MainConfig;
import com.lbfarmer.scheduler.SchedulerAdapter;
import com.lbfarmer.util.MessageUtil;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.entity.Player;
import java.time.Duration;
import java.util.Objects;
import java.util.UUID;

/** Config-driven online player notification facade. */
public final class NotificationService {
    private final MainConfig config; private final SchedulerAdapter scheduler;
    public NotificationService(MainConfig config,SchedulerAdapter scheduler){this.config=Objects.requireNonNull(config);this.scheduler=Objects.requireNonNull(scheduler);}
    public void notify(UUID id,String message){Player p=Bukkit.getPlayer(id);if(p!=null)chat(p,MessageUtil.prefixed(message,java.util.Map.of()));}
    public void message(Player p,String message){if(p!=null)chat(p,MessageUtil.prefixed(message,java.util.Map.of()));}
    public void chat(Player p,Component c){if(config.chatNotifications())scheduler.runFor(p,()->p.sendMessage(c));}
    public void actionbar(Player p,Component c){if(config.actionbarNotifications())scheduler.runFor(p,()->p.sendActionBar(c));}
    public void title(Player p,Component title,Component subtitle){if(config.titleNotifications())scheduler.runFor(p,()->p.showTitle(Title.title(title,subtitle,Title.Times.times(Duration.ofMillis(250),Duration.ofSeconds(2),Duration.ofMillis(500)))));}
    public void sound(Player p,Sound sound,float volume,float pitch){if(config.soundNotifications())scheduler.runFor(p,()->p.playSound(p.getLocation(),sound,volume,pitch));}
    public void particle(Player p,Particle particle,int count){if(config.particleNotifications())scheduler.runFor(p,()->p.spawnParticle(particle,p.getLocation().add(0,1,0),Math.max(0,count)));}
    public BossBar bossbar(Player p,Component name,float progress){BossBar bar=BossBar.bossBar(name,Math.max(0,Math.min(1,progress)),BossBar.Color.PURPLE,BossBar.Overlay.PROGRESS);if(config.bossbarNotifications())scheduler.runFor(p,()->p.showBossBar(bar));return bar;}
}
