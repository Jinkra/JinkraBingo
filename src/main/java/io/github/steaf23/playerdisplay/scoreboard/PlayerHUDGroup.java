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
        if (this.huds.stream().noneMatch(other -> player.getUniqueId().equals(other.getPlayerId()))) {
            PlayerHUD hud = this.createHUDForPlayer(player);
            this.registry.addPlayerHUD(hud);
            this.huds.add(hud);
        }
    }

    public void removePlayer(Player player) {
        this.huds.removeIf(h -> {
            if (h.getPlayerId().equals(player.getUniqueId())) {
                this.registry.removeHUD(h);
                return true;
            } else {
                return false;
            }
        });
    }

    public void removeAllPlayers() {
        for (PlayerHUD hud : this.huds) {
            this.registry.removeHUD(hud);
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
