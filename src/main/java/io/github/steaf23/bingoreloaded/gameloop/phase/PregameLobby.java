package io.github.steaf23.bingoreloaded.gameloop.phase;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.data.config.BingoConfigurationData;
import io.github.steaf23.bingoreloaded.data.config.BingoOptions;
import io.github.steaf23.bingoreloaded.event.BingoSettingsUpdatedEvent;
import io.github.steaf23.bingoreloaded.event.ParticipantJoinedTeamEvent;
import io.github.steaf23.bingoreloaded.event.ParticipantLeftTeamEvent;
import io.github.steaf23.bingoreloaded.event.PlayerJoinedSessionWorldEvent;
import io.github.steaf23.bingoreloaded.event.PlayerLeftSessionWorldEvent;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.gameloop.vote.VoteCategory;
import io.github.steaf23.bingoreloaded.gameloop.vote.VoteTicket;
import io.github.steaf23.bingoreloaded.gui.hud.BingoSettingsHUDGroup;
import io.github.steaf23.bingoreloaded.gui.hud.DisabledBingoSettingsHUDGroup;
import io.github.steaf23.bingoreloaded.gui.inventory.TeamSelectionMenu;
import io.github.steaf23.bingoreloaded.gui.inventory.VoteMenu;
import io.github.steaf23.bingoreloaded.settings.PlayerKit;
import io.github.steaf23.bingoreloaded.util.timer.CountdownTimer;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.scoreboard.HUDRegistry;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.jetbrains.annotations.NotNull;

public class PregameLobby implements GamePhase {
    private final BingoSession session;
    private final Map<UUID, VoteTicket> votes;
    private final BingoConfigurationData config;
    private final MenuBoard menuBoard;
    private final CountdownTimer playerCountTimer;
    private final BingoSettingsHUDGroup settingsHUD;
    private boolean playerCountTimerPaused = false;
    private boolean gameStarted = false;

    public PregameLobby(MenuBoard menuBoard, HUDRegistry hudRegistry, BingoSession session, BingoConfigurationData config) {
        this.menuBoard = menuBoard;
        this.session = session;
        this.votes = new HashMap<>();
        this.config = config;
        this.playerCountTimer = new CountdownTimer(config.getOptionValue(BingoOptions.PLAYER_WAIT_TIME), session);
        if (config.getOptionValue(BingoOptions.DISABLE_SCOREBOARD_SIDEBAR)) {
            this.settingsHUD = new DisabledBingoSettingsHUDGroup(hudRegistry);
        } else {
            this.settingsHUD = new BingoSettingsHUDGroup(hudRegistry);
        }

        this.playerCountTimer.addNotifier(time -> {
            this.settingsHUD.setStatus(BingoMessage.STARTING_STATUS.asPhrase(Component.text(String.valueOf(time))));
            if (time == 10L) {
                BingoMessage.STARTING_STATUS.sendToAudience(session, Component.text(time).color(NamedTextColor.GOLD));
            }

            if (time == 0L) {
                this.gameStarted = true;
                session.startGame();
            } else if (time <= 5L) {
                BingoMessage.STARTING_STATUS.sendToAudience(session, Component.text(time).color(NamedTextColor.RED));
            }
        });
    }

    public void voteGamemode(String gamemode, HumanEntity player) {
        this.registerVote(VoteTicket.CATEGORY_GAMEMODE, gamemode, player);
    }

    public void voteCard(@NotNull String card, HumanEntity player) {
        this.registerVote(VoteTicket.CATEGORY_CARD, card, player);
    }

    public void voteKit(String kit, HumanEntity player) {
        this.registerVote(VoteTicket.CATEGORY_KIT, kit, player);
    }

    public void voteCardsize(String cardSize, HumanEntity player) {
        this.registerVote(VoteTicket.CATEGORY_CARDSIZE, cardSize, player);
    }

    public void registerVote(VoteCategory<?> category, @NotNull String value, HumanEntity player) {
        if (!this.config.getOptionValue(BingoOptions.USE_VOTE_SYSTEM)) {
            ConsoleMessenger.warn("Players cannot vote because useVoteSystem is set to false in config.yml!");
        } else {
            VoteTicket ticket = this.votes.getOrDefault(player.getUniqueId(), new VoteTicket());
            if (!value.equals(ticket.getVote(category))) {
                if (!ticket.addVote(category, value)) {
                    ConsoleMessenger.error("Player cannot vote for " + category + " " + value);
                } else {
                    this.votes.put(player.getUniqueId(), ticket);
                    int count = 0;

                    for (VoteTicket t : this.votes.values()) {
                        if (value.equals(t.getVote(category))) {
                            count++;
                        }
                    }

                    BingoMessage.VOTE_COUNT
                        .sendToAudience(
                            this.session, Component.text(count).color(NamedTextColor.GOLD), category.asComponent(), category.getValueComponent(value)
                        );
                }
            }
        }
    }

    private void giveVoteItem(Player player) {
        player.getInventory().addItem(new ItemStack[]{PlayerKit.VOTE_ITEM.buildItem(true)});
    }

    private void giveTeamItem(Player player) {
        player.getInventory().addItem(new ItemStack[]{PlayerKit.TEAM_ITEM.buildItem(false)});
    }

    private void initializePlayer(Player player) {
        player.teleport(new Location(player.getWorld(), -35.0, 142.0, -50.0));
        this.settingsHUD.addPlayer(player);
        player.getInventory().clear();
        if (this.config.getOptionValue(BingoOptions.USE_VOTE_SYSTEM)
            && !this.config.getOptionValue(BingoOptions.VOTE_USING_COMMANDS_ONLY)
            && !this.config.getOptionValue(BingoOptions.VOTE_LIST).isEmpty()) {
            this.giveVoteItem(player);
        }

        if (!this.config.getOptionValue(BingoOptions.SELECT_TEAMS_USING_COMMANDS_ONLY)) {
            this.giveTeamItem(player);
        }
    }

    public void pausePlayerCountTimer() {
        this.playerCountTimerPaused = true;
        this.playerCountTimer.stop();
        this.settingsHUD.setStatus(BingoMessage.WAIT_STATUS.asPhrase());
    }

    public void resumePlayerCountTimer() {
        this.playerCountTimerPaused = false;
        int playerCount = this.session.teamManager.getParticipantCount();
        if (playerCount == 0) {
            this.settingsHUD.setStatus(BingoMessage.WAIT_STATUS.asPhrase());
        } else {
            this.settingsHUD.setStatus(BingoMessage.PLAYER_STATUS.asPhrase(Component.text(playerCount)));
        }

        this.startPlayerCountTimerIfMinCountReached();
    }

    public void playerCountTimerTogglePause() {
        if (this.playerCountTimerPaused) {
            this.resumePlayerCountTimer();
        } else {
            this.pausePlayerCountTimer();
        }
    }

    private void startPlayerCountTimerIfMinCountReached() {
        Boolean autoStart = this.config.getOptionValue(BingoOptions.SLATT_AUTO_START);
        if (autoStart != null && autoStart) {
            int minimumPlayerCount = this.config.getOptionValue(BingoOptions.MINIMUM_PLAYER_COUNT);
            if (minimumPlayerCount != 0 && !this.gameStarted) {
                if (this.session.teamManager.getParticipantCount() >= minimumPlayerCount) {
                    if (!this.playerCountTimer.isRunning() && !this.playerCountTimerPaused) {
                        this.playerCountTimer.start();
                        if (this.playerCountTimer.getTime() > 10L) {
                            BingoMessage.STARTING_STATUS
                                .sendToAudience(
                                    this.session, Component.text(this.config.getOptionValue(BingoOptions.PLAYER_WAIT_TIME)).color(NamedTextColor.GOLD)
                                );
                        }
                    }
                }
            }
        }
    }

    @Nullable
    @Override
    public BingoSession getSession() {
        return this.session;
    }

    @Override
    public void setup() {
        int playerCount = this.session.teamManager.getParticipantCount();
        this.settingsHUD.updateSettings(this.session.settingsBuilder.view(), this.config);
        if (playerCount == 0) {
            this.settingsHUD.setStatus(BingoMessage.WAIT_STATUS.asPhrase());
        } else {
            this.settingsHUD.setStatus(BingoMessage.PLAYER_STATUS.asPhrase(Component.text(playerCount)));
        }

        BingoReloaded.scheduleTask(t -> {
            if (!this.gameStarted) {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    if (this.session.hasPlayer(p)) {
                        this.initializePlayer(p.getPlayer());
                    }
                }

                this.startPlayerCountTimerIfMinCountReached();
            }
        }, 10L);
    }

    @Override
    public void end() {
        this.playerCountTimer.stop();
        this.settingsHUD.removeAllPlayers();
    }

    @Override
    public void handlePlayerJoinedSessionWorld(PlayerJoinedSessionWorldEvent event) {
        this.initializePlayer(event.getPlayer());
    }

    @Override
    public void handlePlayerLeftSessionWorld(PlayerLeftSessionWorldEvent event) {
        this.settingsHUD.removePlayer(event.getPlayer());
        this.session.teamManager.removeMemberFromTeam(this.session.teamManager.getPlayerAsParticipant(event.getPlayer()));
    }

    @Override
    public void handleSettingsUpdated(BingoSettingsUpdatedEvent event) {
        this.settingsHUD.updateSettings(event.getNewSettings(), this.config);
    }

    @Override
    public void handlePlayerInteract(PlayerInteractEvent event) {
        if (event.getItem() != null && event.getItem().getType() != Material.AIR) {
            if (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK) {
                if (PlayerKit.VOTE_ITEM.isCompareKeyEqual(event.getItem())) {
                    event.setCancelled(true);
                    VoteMenu menu = new VoteMenu(this.menuBoard, this.config.getOptionValue(BingoOptions.VOTE_LIST), this);
                    menu.open(event.getPlayer());
                } else if (PlayerKit.TEAM_ITEM.isCompareKeyEqual(event.getItem())) {
                    event.setCancelled(true);
                    TeamSelectionMenu teamSelection = new TeamSelectionMenu(this.menuBoard, this.session);
                    teamSelection.open(event.getPlayer());
                }
            }
        }
    }

    @Override
    public void handleParticipantJoinedTeam(ParticipantJoinedTeamEvent event) {
        if (event.getParticipant() != null) {
            event.getParticipant().sessionPlayer().ifPresent(this.settingsHUD::addPlayer);
        }

        this.settingsHUD.setStatus(BingoMessage.PLAYER_STATUS.asPhrase(Component.text(this.session.teamManager.getParticipantCount())));
        if (this.playerCountTimer.isRunning() && this.playerCountTimer.getTime() > 10L) {
            event.getParticipant()
                .sessionPlayer()
                .ifPresent(p -> BingoMessage.STARTING_STATUS.sendToAudience(p, Component.text(this.playerCountTimer.getTime()).color(NamedTextColor.GOLD)));
        }

        this.startPlayerCountTimerIfMinCountReached();
    }

    @Override
    public void handleParticipantLeftTeam(ParticipantLeftTeamEvent event) {
        int playerCount = this.session.teamManager.getParticipantCount();
        if (playerCount == 0) {
            this.settingsHUD.setStatus(BingoMessage.WAIT_STATUS.asPhrase());
        } else {
            this.settingsHUD.setStatus(BingoMessage.PLAYER_STATUS.asPhrase(Component.text(playerCount + "")));
        }

        BingoReloaded.scheduleTask(
            t -> {
                if (this.session.teamManager.getParticipantCount() < this.config.getOptionValue(BingoOptions.MINIMUM_PLAYER_COUNT)
                    && this.playerCountTimer.isRunning()) {
                    this.playerCountTimer.stop();
                }
            }
        );
    }

    public void handlePlayerRespawn(PlayerRespawnEvent event) {
        this.initializePlayer(event.getPlayer());
    }

    public Collection<VoteTicket> getAllVotes() {
        List<VoteTicket> result = new ArrayList<>();

        for (UUID playerId : this.votes.keySet()) {
            result.add(this.votes.get(playerId));
        }

        return result;
    }
}
