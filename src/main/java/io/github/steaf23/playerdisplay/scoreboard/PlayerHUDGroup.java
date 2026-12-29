package io.github.steaf23.playerdisplay.scoreboard;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

public abstract class PlayerHUDGroup {
    protected final Map<String, Component[]> registeredFields;
    private final List<PlayerHUD> huds = new ArrayList<>();
    private final HUDRegistry registry;

    public PlayerHUDGroup(HUDRegistry registry) {
        this.registry = registry;
        this.registeredFields = new HashMap<>();
    }

    protected abstract PlayerHUD createHUDForPlayer(Player var1);

    public void addPlayer(Player player) {
        PlayerHUD hud = this.createHUDForPlayer(player);
        if (!this.huds.stream().anyMatch(other -> hud.getPlayerId().equals(other.getPlayerId()))) {
            this.registry.addPlayerHUD(hud);
            this.huds.add(hud);
        }
    }

    public void removePlayer(Player player) {
        this.registry.removePlayerHUD(player.getUniqueId());
        this.huds.removeIf(h -> h.getPlayerId().equals(player.getUniqueId()));
    }

    public void removeAllPlayers() {
        for (PlayerHUD hud : this.huds) {
            this.registry.removePlayerHUD(hud.getPlayerId());
        }

        this.huds.clear();
    }

    public void updateVisible() {
        this.huds.forEach(PlayerHUD::update);
    }

    public void addSidebarArgument(String key, Component... text) {
        this.registeredFields.put(key, text);
    }
}
