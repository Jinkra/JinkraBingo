package io.github.steaf23.bingoreloaded.gui.hud;

import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.data.config.BingoConfigurationData;
import io.github.steaf23.bingoreloaded.settings.BingoSettings;
import io.github.steaf23.playerdisplay.scoreboard.HUDRegistry;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class DisabledBingoSettingsHUDGroup extends BingoSettingsHUDGroup {
    public DisabledBingoSettingsHUDGroup(HUDRegistry registry, BingoSession session) {
        super(registry, session);
    }

    @Override
    public void removeAllPlayers() {
    }

    @Override
    public void removePlayer(Player player) {
    }

    @Override
    public void addPlayer(Player player) {
    }

    @Override
    public void updateSettings(@Nullable BingoSettings settings, BingoConfigurationData config) {
    }

    @Override
    public void setStatus(@NotNull Component status) {
    }
}
