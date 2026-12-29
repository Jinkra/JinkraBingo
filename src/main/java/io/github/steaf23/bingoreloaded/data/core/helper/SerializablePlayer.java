package io.github.steaf23.bingoreloaded.data.core.helper;

import java.util.UUID;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

public class SerializablePlayer {
    public String pluginVersion;
    public UUID playerId;
    public Location location;
    public double health;
    public int hunger;
    public GameMode gamemode;
    public Location spawnPoint;
    public int xpLevel;
    public float xpPoints;
    public ItemStack[] inventory;
    public ItemStack[] enderInventory;

    @NotNull
    public static SerializablePlayer fromPlayer(@NotNull JavaPlugin plugin, @NotNull Player player) {
        SerializablePlayer data = new SerializablePlayer();
        data.pluginVersion = plugin.getPluginMeta().getVersion();
        data.playerId = player.getUniqueId();
        data.location = player.getLocation();
        data.health = player.getHealth();
        data.hunger = player.getFoodLevel();
        data.gamemode = player.getGameMode();
        data.spawnPoint = player.getRespawnLocation() == null ? player.getWorld().getSpawnLocation() : player.getRespawnLocation();
        data.xpLevel = player.getLevel();
        data.xpPoints = player.getExp();
        data.inventory = player.getInventory().getContents();
        data.enderInventory = player.getEnderChest().getContents();
        return data;
    }

    public static SerializablePlayer reset(JavaPlugin plugin, Player player, Location location) {
        SerializablePlayer data = new SerializablePlayer();
        data.pluginVersion = plugin.getPluginMeta().getVersion();
        data.location = location;
        data.playerId = player.getUniqueId();
        data.health = 20.0;
        data.hunger = 20;
        data.gamemode = player.getGameMode();
        data.spawnPoint = null;
        data.xpLevel = 0;
        data.xpPoints = 0.0F;
        data.inventory = new ItemStack[player.getInventory().getSize()];
        data.enderInventory = new ItemStack[player.getEnderChest().getSize()];
        return data;
    }

    public void apply(Player player) {
        if (this.playerId.equals(player.getUniqueId())) {
            player.teleport(this.location, TeleportCause.PLUGIN);
            player.setHealth(this.health);
            player.setFoodLevel(this.hunger);
            player.setGameMode(this.gamemode);
            player.setRespawnLocation(this.spawnPoint, true);
            player.setLevel(this.xpLevel);
            player.setExp(this.xpPoints);
            player.getInventory().clear();
            if (this.inventory != null) {
                player.getInventory().setContents(this.inventory);
            }

            player.getEnderChest().clear();
            if (this.enderInventory != null) {
                player.getEnderChest().setContents(this.enderInventory);
            }

            player.updateInventory();
        }
    }
}
