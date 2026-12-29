package io.github.steaf23.bingoreloaded.player;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

public class PlayerRespawnManager {
    private final Map<UUID, PlayerRespawnManager.DeadPlayer> deadPlayers = new HashMap<>();
    private final BukkitTask task;

    public PlayerRespawnManager(Plugin plugin, int respawnPeriodSeconds) {
        this.task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            this.deadPlayers.values().removeIf(player -> System.currentTimeMillis() > player.deathTime + (long)respawnPeriodSeconds * 1000L);
        }, 0L, 20L);
    }

    public void stop() {
        this.task.cancel();
        this.deadPlayers.clear();
    }

    public void addPlayer(UUID playerId, Location deathLocation) {
        this.deadPlayers.put(playerId, new PlayerRespawnManager.DeadPlayer(deathLocation, System.currentTimeMillis()));
    }

    public Optional<Location> removeDeadPlayer(UUID playerId) {
        PlayerRespawnManager.DeadPlayer player = this.deadPlayers.remove(playerId);
        return player == null ? Optional.empty() : Optional.of(player.deathLocation);
    }

    private static record DeadPlayer(Location deathLocation, Long deathTime) {
    }
}
