package io.github.steaf23.bingoreloaded.gui.hud;

import io.github.steaf23.bingoreloaded.data.ScoreboardData;
import io.github.steaf23.bingoreloaded.data.config.BingoConfigurationData;
import io.github.steaf23.bingoreloaded.data.config.BingoOptions;
import io.github.steaf23.bingoreloaded.gui.inventory.EffectOptionFlags;
import io.github.steaf23.bingoreloaded.settings.BingoGamemode;
import io.github.steaf23.bingoreloaded.settings.BingoSettings;
import io.github.steaf23.playerdisplay.scoreboard.HUDRegistry;
import io.github.steaf23.playerdisplay.scoreboard.PlayerHUD;
import io.github.steaf23.playerdisplay.scoreboard.PlayerHUDGroup;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class BingoSettingsHUDGroup extends PlayerHUDGroup {
    private final ScoreboardData.SidebarTemplate settingsBoardTemplate = new ScoreboardData().loadTemplate("lobby", this.registeredFields);

    public BingoSettingsHUDGroup(HUDRegistry registry) {
        super(registry);
        this.setStatus(Component.empty());
    }

    @Override
    protected PlayerHUD createHUDForPlayer(Player player) {
        return new TemplatedPlayerHUD(player, "Bingo Settings", this.settingsBoardTemplate);
    }

    public void setStatus(@NotNull Component status) {
        this.addSidebarArgument("status", new Component[]{status.color(NamedTextColor.RED)});
        this.updateVisible();
    }

    public void updateSettings(@NotNull BingoSettings settings, BingoConfigurationData config) {
        this.addSidebarArgument("gamemode", new Component[]{settings.mode().asComponent()});
        this.addSidebarArgument("card_size", new Component[]{settings.size().asComponent()});
        this.addSidebarArgument("kit", new Component[]{settings.kit().getDisplayName()});
        this.addSidebarArgument(
            "team_size",
            new Component[]{
                (Component)(config.getOptionValue(BingoOptions.SINGLE_PLAYER_TEAMS)
                    ? Component.text("1").color(NamedTextColor.AQUA)
                    : Component.text(Integer.toString(settings.maxTeamSize())))
            }
        );
        this.addSidebarArgument(
            "duration",
            new Component[]{
                (Component)(settings.useCountdown()
                    ? Component.text(Integer.toString(settings.countdownDuration()))
                    : Component.text("∞").color(NamedTextColor.AQUA))
            }
        );
        this.addSidebarArgument("effects", EffectOptionFlags.effectsToText(settings.effects()));
        this.addSidebarArgument("seed", new Component[]{Component.text(settings.seed())});
        this.addSidebarArgument(
            "goal", new Component[]{Component.text(settings.mode() == BingoGamemode.COMPLETE ? settings.completeGoal() : settings.hotswapGoal())}
        );
        this.addSidebarArgument(
            "expire_hotswap",
            new Component[]{settings.expireHotswapTasks() ? Component.text("✔").color(NamedTextColor.GREEN) : Component.text("✕").color(NamedTextColor.RED)}
        );
        this.addSidebarArgument(
            "separate_cards",
            new Component[]{settings.differentCardPerTeam() ? Component.text("✔").color(NamedTextColor.GREEN) : Component.text("✕").color(NamedTextColor.RED)}
        );
        this.updateVisible();
    }
}
