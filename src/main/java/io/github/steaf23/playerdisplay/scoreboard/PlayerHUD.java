package io.github.steaf23.playerdisplay.scoreboard;

import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class PlayerHUD {
    protected final SidebarHUD sidebar;
    private final UUID playerId;

    public PlayerHUD(UUID player, SidebarHUD sidebar) {
        this.playerId = player;
        this.sidebar = sidebar;
    }

    public void update() {
        Player player = Bukkit.getPlayer(this.playerId);
        if (player != null) {
            this.sidebar.applyToPlayer(player);
        }
    }

    public void removeFromPlayer() {
        this.sidebar.removeAll();
    }

    public UUID getPlayerId() {
        return this.playerId;
    }
}
