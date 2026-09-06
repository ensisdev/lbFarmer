package com.lbfarmer.hook.hologram;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dependency-free hologram provider built on Paper's {@link TextDisplay}
 * entities. Lines are stacked as separate displays, so the marker needs no
 * third-party plugin and works on any Paper server.
 */
public final class TextDisplayHook implements HologramHook {
    private static final double LINE_SPACING = 0.3D;
    private static final double BASE_OFFSET = 1.0D;

    private final Map<String, Marker> markers = new ConcurrentHashMap<>();
    private volatile com.lbfarmer.config.HologramConfig config;

    @Override public String providerName() { return "TextDisplay"; }
    @Override public boolean isAvailable() { return true; }

    public void applyConfig(com.lbfarmer.config.HologramConfig config) { this.config = config; }

    @Override public boolean create(String id, Location location, List<String> lines) {
        if (id == null || location == null || location.getWorld() == null || lines == null || lines.isEmpty()) return false;
        delete(id);
        List<TextDisplay> displays = new ArrayList<>(lines.size());
        for (int i = 0; i < lines.size(); i++) {
            double dy = BASE_OFFSET + (lines.size() - 1 - i) * LINE_SPACING;
            Location lineLocation = location.clone().add(0, dy, 0);
            TextDisplay display = location.getWorld().spawn(lineLocation, TextDisplay.class);
            configure(display, lines.get(i));
            displays.add(display);
        }
        markers.put(id, new Marker(location.getWorld().getUID(), location.getX(), location.getY(), location.getZ(),
                List.copyOf(lines), List.copyOf(displays)));
        return true;
    }

    @Override public boolean update(String id, List<String> lines) {
        Marker marker = markers.get(id);
        if (marker == null || lines == null || lines.isEmpty()) return false;
        if (marker.displays().size() != lines.size() || anyInvalid(marker.displays())) {
            Location location = marker.location();
            return location != null && create(id, location, lines);
        }
        for (int i = 0; i < lines.size(); i++) {
            TextDisplay display = marker.displays().get(i);
            if (display == null || !display.isValid()) {
                Location location = marker.location();
                return location != null && create(id, location, lines);
            }
            display.setText(serialize(lines.get(i)));
        }
        return true;
    }

    @Override public boolean delete(String id) {
        Marker marker = markers.remove(id);
        if (marker == null) return false;
        for (TextDisplay display : marker.displays()) if (display != null && display.isValid()) display.remove();
        return true;
    }

    @Override public void onChunkLoad(Chunk chunk) {
        if (chunk == null) return;
        for (Map.Entry<String, Marker> entry : markers.entrySet()) {
            Marker marker = entry.getValue();
            Location location = marker.location();
            if (location == null || !location.getWorld().equals(chunk.getWorld())) continue;
            if ((location.getBlockX() >> 4) != chunk.getX() || (location.getBlockZ() >> 4) != chunk.getZ()) continue;
            if (anyInvalid(marker.displays())) create(entry.getKey(), location, marker.lines());
        }
    }

    private void configure(TextDisplay display, String raw) {
        display.setText(serialize(raw));
        com.lbfarmer.config.HologramConfig cfg = config;
        Display.Billboard billboard = Display.Billboard.CENTER;
        int opacity = 210;
        if (cfg != null) {
            try { billboard = Display.Billboard.valueOf(cfg.billboard()); } catch (IllegalArgumentException ignored) { }
            opacity = cfg.opacity();
            try {
                double[] scale = cfg.scale();
                display.setTransformation(new org.bukkit.util.Transformation(
                        new org.joml.Vector3f((float) cfg.translation()[0], (float) cfg.translation()[1], (float) cfg.translation()[2]),
                        new org.joml.Quaternionf(),
                        new org.joml.Vector3f((float) scale[0], (float) scale[1], (float) scale[2]),
                        new org.joml.Quaternionf()));
            } catch (Exception ignored) { }
            try { display.setBrightness(new Display.Brightness(cfg.brightness(), cfg.brightness())); } catch (Exception ignored) { }
            try { display.setViewRange(cfg.viewRange() / 64.0f); } catch (Exception ignored) { }
            display.setSeeThrough(cfg.seeThrough());
            display.setShadowed(cfg.shadow());
            try { display.setBackgroundColor(org.bukkit.Color.fromARGB(cfg.background())); } catch (Exception ignored) { }
        }
        display.setBillboard(billboard);
        display.setTextOpacity((byte) opacity);
        display.setGravity(false);
        display.setPersistent(false);
        display.setInvulnerable(true);
    }

    private String serialize(String raw) {
        return LegacyComponentSerializer.legacyAmpersand().serialize(LegacyComponentSerializer.legacyAmpersand().deserialize(raw));
    }

    private boolean anyInvalid(List<TextDisplay> displays) {
        for (TextDisplay display : displays) if (display == null || !display.isValid()) return true;
        return false;
    }

    private record Marker(UUID worldId, double x, double y, double z, List<String> lines, List<TextDisplay> displays) {
        Location location() {
            World world = Bukkit.getWorld(worldId);
            return world == null ? null : new Location(world, x, y, z);
        }
    }
}