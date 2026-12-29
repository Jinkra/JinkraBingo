package io.github.steaf23.playerdisplay.scoreboard;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class HUDRegistry implements Listener {
    List<PlayerHUD> huds = new ArrayList<>();

    @EventHandler
    public void handlePlayerJoined(PlayerJoinEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        this.huds.stream().filter(hud -> hud.getPlayerId().equals(playerId)).forEach(PlayerHUD::update);
    }

    public void addPlayerHUD(PlayerHUD hud) {
        this.huds.add(hud);
    }

    public void removePlayerHUD(UUID playerId) {
        for (PlayerHUD hud : this.huds) {
            if (playerId.equals(hud.getPlayerId())) {
                hud.removeFromPlayer();
                this.huds.remove(hud);
                break;
            }
        }
    }
}
