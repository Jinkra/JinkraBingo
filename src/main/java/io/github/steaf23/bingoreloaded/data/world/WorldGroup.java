package io.github.steaf23.bingoreloaded.data.world;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.jetbrains.annotations.Nullable;

public record WorldGroup(String worldName, UUID overworldId, UUID netherId, UUID endId) {
    public void teleportPlayer(Player player) {
        player.teleport(Bukkit.getWorld(this.overworldId).getSpawnLocation(), TeleportCause.PLUGIN);
    }

    @Nullable
    public World getOverworld() {
        return this.overworldId == null ? null : Bukkit.getWorld(this.overworldId);
    }

    @Nullable
    public World getNetherWorld() {
        return this.netherId == null ? null : Bukkit.getWorld(this.netherId);
    }

    @Nullable
    public World getEndWorld() {
        return this.endId == null ? null : Bukkit.getWorld(this.endId);
    }

    public boolean hasWorld(UUID uuid) {
        return this.overworldId.equals(uuid) || this.netherId.equals(uuid) || this.endId.equals(uuid);
    }

    public Set<Player> getPlayers() {
        Set<Player> players = new HashSet<>();
        if (this.getOverworld() != null) {
            players.addAll(this.getOverworld().getPlayers());
        }

        if (this.getNetherWorld() != null) {
            players.addAll(this.getNetherWorld().getPlayers());
        }

        if (this.getEndWorld() != null) {
            players.addAll(this.getEndWorld().getPlayers());
        }

        return players;
    }
}
