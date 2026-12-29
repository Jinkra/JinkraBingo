package io.github.steaf23.bingoreloaded.gameloop.phase;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.data.config.BingoOptions;
import io.github.steaf23.bingoreloaded.event.BingoSettingsUpdatedEvent;
import io.github.steaf23.bingoreloaded.event.PlayerJoinedSessionWorldEvent;
import io.github.steaf23.bingoreloaded.event.PlayerLeftSessionWorldEvent;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.settings.PlayerKit;
import io.github.steaf23.bingoreloaded.util.timer.CountdownTimer;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.util.ArrayList;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.checkerframework.checker.nullness.qual.Nullable;

public class PostGamePhase implements GamePhase {
    private final CountdownTimer timer;
    private final BingoSession session;

    public PostGamePhase(BingoSession session, int durationSeconds) {
        this.session = session;
        this.timer = new CountdownTimer(durationSeconds, session);
    }

    @Nullable
    @Override
    public BingoSession getSession() {
        return this.session;
    }

    @Override
    public void setup() {
        if (this.timer.getStartTime() <= 0) {
            this.advanceToNextGame();
            this.timer.stop();
        } else {
            this.timer.start();
            this.timer.addNotifier(this::onTimerTicks);
            this.sendRestartMessage(this.timer.getTime(), this.session);
        }
    }

    @Override
    public void end() {
        for (BingoTeam team : this.session.teamManager.getActiveTeams()) {
            team.setCard(null);
        }
    }

    @Override
    public void handlePlayerJoinedSessionWorld(PlayerJoinedSessionWorldEvent event) {
        this.sendRestartMessage(this.timer.getTime(), event.getPlayer());
    }

    @Override
    public void handlePlayerLeftSessionWorld(PlayerLeftSessionWorldEvent event) {
    }

    @Override
    public void handleSettingsUpdated(BingoSettingsUpdatedEvent event) {
    }

    @Override
    public void handlePlayerInteract(PlayerInteractEvent event) {
        BingoParticipant participant = this.session.teamManager.getPlayerAsParticipant(event.getPlayer());
        if (participant != null && !participant.sessionPlayer().isEmpty()) {
            if (event.getItem() != null && !event.getItem().getType().isAir()) {
                if (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK) {
                    if (PlayerKit.CARD_ITEM.isCompareKeyEqual(event.getItem())) {
                        event.setCancelled(true);
                        participant.showCard(null);
                    }
                }
            }
        }
    }

    private void onTimerTicks(long timeLeft) {
        if (timeLeft == 0L) {
            this.advanceToNextGame();
            this.timer.stop();
        } else if (timeLeft == 5L) {
            this.sendRestartMessage(timeLeft, this.session);
        }
    }

    private void advanceToNextGame() {
        this.teleportPlayersToLobby();
        BingoReloaded plugin = BingoReloaded.getInstance();
        boolean resetEnabled = plugin.config().getOptionValue(BingoOptions.SLATT_RESET_WORLD_EACH_GAME);
        boolean multiple = plugin.config().getOptionValue(BingoOptions.CONFIGURATION) == BingoOptions.PluginConfiguration.MULTIPLE;
        if (!resetEnabled) {
            this.session.prepareNextGame();
        } else if (!multiple) {
            ConsoleMessenger.warn("SLATT: slattResetWorldEachGame 需要 configuration: MULTIPLE，当前是 SINGULAR，主世界无法卸载，已跳过地图重置。");
            this.session.prepareNextGame();
        } else {
            this.session.sendMessage(Component.text("正在重置地图，请稍候…").color(NamedTextColor.YELLOW));
            String worldName = this.session.getWorldName();
            BingoReloaded.scheduleTask(t -> {
                if (!plugin.getGameManager().resetSessionWorld(worldName)) {
                    ConsoleMessenger.error("SLATT: 地图重置失败，回退到普通的开下一局流程。");
                    this.session.prepareNextGame();
                }
            }, 1L);
        }
    }

    private void teleportPlayersToLobby() {
        String lobbyName = BingoReloaded.getInstance().config().getOptionValue(BingoOptions.SLATT_LOBBY_WORLD);
        World lobby = lobbyName == null ? null : Bukkit.getWorld(lobbyName);
        if (lobby != null) {
            Location spawnLocation = new Location(lobby, -35.0, 142.0, -50.0);

            for (Player p : new ArrayList<>(this.session.getOverworld().getPlayers())) {
                p.teleport(spawnLocation);
            }
        }
    }

    public void sendRestartMessage(long timeLeft, Audience audience) {
        BingoMessage.POST_GAME_START.sendToAudience(audience, NamedTextColor.RED, Component.text(timeLeft).color(NamedTextColor.BLUE));
    }
}
