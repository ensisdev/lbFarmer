package com.lbfarmer.hook.interaction;

import org.bukkit.Bukkit;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * Registers a Bukkit listener for an event class that is only available at
 * runtime (provider events like NpcInteractEvent). Fail-closed: false when
 * the class or registration is unavailable.
 */
public final class ReflectiveEvents {
    private ReflectiveEvents() { }

    public static boolean register(JavaPlugin plugin, String eventClassName,
                                   EventPriority priority, BiConsumer<Listener, Event> handler) {
        Objects.requireNonNull(plugin);
        Objects.requireNonNull(eventClassName);
        Objects.requireNonNull(handler);
        try {
            Class<?> raw = Class.forName(eventClassName, false, ReflectiveEvents.class.getClassLoader());
            if (!Event.class.isAssignableFrom(raw)) return false;
            @SuppressWarnings("unchecked")
            Class<? extends Event> eventClass = (Class<? extends Event>) raw;
            Listener listener = new Listener() { };
            plugin.getServer().getPluginManager()
                    .registerEvent(eventClass, listener, priority, (l, e) -> handler.accept(l, e), plugin);
            return true;
        } catch (ClassNotFoundException | LinkageError | IllegalArgumentException e) {
            return false;
        }
    }
}
