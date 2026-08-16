package com.lbfarmer.gui.framework;

import com.destroystokyo.paper.profile.ProfileProperty;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.Objects;
import java.util.UUID;

/** Supported Paper profile-based custom skull creation. */
public final class SkullTextureUtil {
    private SkullTextureUtil(){}
    public static ItemStack create(String value){Objects.requireNonNull(value);ItemStack head=new ItemStack(Material.PLAYER_HEAD);SkullMeta meta=(SkullMeta)head.getItemMeta();var profile=Bukkit.createProfile(UUID.randomUUID());if(value.startsWith("http://")||value.startsWith("https://")){try{var textures=profile.getTextures();textures.setSkin(new URL(value));profile.setTextures(textures);}catch(MalformedURLException e){throw new IllegalArgumentException("Invalid texture URL",e);}}else profile.setProperty(new ProfileProperty("textures",value));meta.setPlayerProfile(profile);head.setItemMeta(meta);return head;}
}
