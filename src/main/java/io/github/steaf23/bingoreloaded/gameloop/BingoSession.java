package io.github.steaf23.bingoreloaded.gameloop;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.command.BotCommand;
import io.github.steaf23.bingoreloaded.data.BingoCardData;
import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.data.config.BingoConfigurationData;
import io.github.steaf23.bingoreloaded.data.config.BingoOptions;
import io.github.steaf23.bingoreloaded.data.world.WorldGroup;
import io.github.steaf23.bingoreloaded.event.BingoEndedEvent;
import io.github.steaf23.bingoreloaded.event.BingoPlaySoundEvent;
import io.github.steaf23.bingoreloaded.event.BingoSettingsUpdatedEvent;
import io.github.steaf23.bingoreloaded.event.ParticipantJoinedTeamEvent;
import io.github.steaf23.bingoreloaded.event.ParticipantLeftTeamEvent;
import io.github.steaf23.bingoreloaded.event.PlayerJoinedSessionWorldEvent;
import io.github.steaf23.bingoreloaded.event.PlayerLeftSessionWorldEvent;
import io.github.steaf23.bingoreloaded.event.PrepareNextBingoGameEvent;
import io.github.steaf23.bingoreloaded.gameloop.phase.BingoGame;
import io.github.steaf23.bingoreloaded.gameloop.phase.GamePhase;
import io.github.steaf23.bingoreloaded.gameloop.phase.PostGamePhase;
import io.github.steaf23.bingoreloaded.gameloop.phase.PregameLobby;
import io.github.steaf23.bingoreloaded.gameloop.vote.VoteCategory;
import io.github.steaf23.bingoreloaded.gameloop.vote.VoteTicket;
import io.github.steaf23.bingoreloaded.gui.hud.BingoGameHUDGroup;
import io.github.steaf23.bingoreloaded.gui.hud.DisabledBingoGameHUDGroup;
import io.github.steaf23.bingoreloaded.gui.hud.TeamDisplay;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.BingoPlayer;
import io.github.steaf23.bingoreloaded.player.team.BasicTeamManager;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.player.team.SoloTeamManager;
import io.github.steaf23.bingoreloaded.player.team.TeamManager;
import io.github.steaf23.bingoreloaded.settings.BingoGamemode;
import io.github.steaf23.bingoreloaded.settings.BingoSettings;
import io.github.steaf23.bingoreloaded.settings.BingoSettingsBuilder;
import io.github.steaf23.bingoreloaded.settings.PlayerKit;
import io.github.steaf23.bingoreloaded.slatt.SlattBroadcasters;
import io.github.steaf23.bingoreloaded.slatt.SlattItemWatcher;
import io.github.steaf23.bingoreloaded.slatt.SlattScoring;
import io.github.steaf23.bingoreloaded.slatt.SlattUi;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.scoreboard.HUDRegistry;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.audience.ForwardingAudience;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World.Environment;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class BingoSession implements ForwardingAudience {
    public BingoSettingsBuilder settingsBuilder;
    public final BingoGameHUDGroup scoreboard;
    public final TeamManager teamManager;
    private final BingoConfigurationData config;
    private final MenuBoard menuBoard;
    private final HUDRegistry hudRegistry;
    private final TeamDisplay teamDisplay;
    private final WorldGroup worlds;
    private GamePhase phase;
    private SlattScoring scoring;
    private BukkitTask abandonTask;

    public void setScoring(@Nullable SlattScoring scoring) {
        this.scoring = scoring;
    }

    @Nullable
    public SlattScoring getScoring() {
        return this.scoring;
    }

    public BingoSession(MenuBoard menuBoard, HUDRegistry hudRegistry, @NotNull WorldGroup worlds, BingoConfigurationData config) {
        this.menuBoard = menuBoard;
        this.hudRegistry = hudRegistry;
        this.worlds = worlds;
        this.config = config;
        boolean showPlayerInScoreboard = config.getOptionValue(BingoOptions.SHOW_PLAYER_IN_SCOREBOARD);
        if (config.getOptionValue(BingoOptions.DISABLE_SCOREBOARD_SIDEBAR)) {
            this.scoreboard = new DisabledBingoGameHUDGroup(hudRegistry, this, showPlayerInScoreboard);
        } else {
            this.scoreboard = new BingoGameHUDGroup(hudRegistry, this, showPlayerInScoreboard);
        }

        this.settingsBuilder = new BingoSettingsBuilder(this);
        if (config.getOptionValue(BingoOptions.SINGLE_PLAYER_TEAMS)) {
            this.teamManager = new SoloTeamManager(this);
        } else {
            this.teamManager = new BasicTeamManager(this);
        }

        this.teamDisplay = new TeamDisplay(this);
        this.phase = null;
        BingoReloaded.getInstance().registerCommand("bingobot", new BotCommand(this));
        BingoReloaded.scheduleTask(t -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (this.hasPlayer(p)) {
                    this.addPlayer(p);
                }
            }
        }, 10L);
        this.prepareNextGame();
    }

    public boolean isRunning() {
        return this.phase instanceof BingoGame;
    }

    public GamePhase phase() {
        return this.phase;
    }

    public void startGame() {
        if (this.phase instanceof PregameLobby lobby) {
            BingoSettingsBuilder var7 = this.determineSettingsByVote(lobby);
            BingoCardData cardsData = new BingoCardData();
            BingoSettings settings = var7 == null ? this.settingsBuilder.view() : var7.view();
            if (!cardsData.getCardNames().contains(settings.card())) {
                BingoMessage.NO_CARD.sendToAudience(this, NamedTextColor.RED, Component.text(settings.card()));
            } else if (this.teamManager.getParticipantCount() == 0) {
                ConsoleMessenger.log("Could not start bingo since no players have joined!", this.worlds.worldName());
                this.teamManager.reset();
            } else {
                this.teamManager.setup();
                long filledTeams = this.teamManager.getActiveTeams().getTeams().stream().filter(t -> !t.getMembers().isEmpty()).count();
                if (filledTeams < 2L) {
                    this.sendMessage(Component.text("至少需要 2 支队伍才能开始游戏，当前只有 " + filledTeams + " 支。").color(NamedTextColor.RED));
                    ConsoleMessenger.log("Could not start bingo: only " + filledTeams + " team(s) filled, need 2.", this.worlds.worldName());
                    this.teamManager.reset();
                } else {
                    this.scoreboard.updateTeamScores();
                    this.phase.end();
                    this.phase = new BingoGame(this, settings, this.config);
                    this.phase.setup();
                }
            }
        } else {
            ConsoleMessenger.error("Cannot start a game on this world if it is not in the lobby phase!");
        }
    }

    public void endGame() {
        if (this.isRunning()) {
            this.phase.end();
        }
    }

    public void pauseAutomaticStart() {
        if (this.phase instanceof PregameLobby lobbyPhase) {
            lobbyPhase.playerCountTimerTogglePause();
        }
    }

    public void prepareNextGame() {
        this.teamManager.reset();
        PrepareNextBingoGameEvent event = new PrepareNextBingoGameEvent(this);
        Bukkit.getPluginManager().callEvent(event);
        if (this.phase != null) {
            this.phase.end();
        }

        this.phase = new PregameLobby(this.menuBoard, this.hudRegistry, this, this.config);
        this.phase.setup();
        // 不换地图时队伍会留到下一局，没回来的人不再占位子
        for (BingoParticipant participant : List.copyOf(this.teamManager.getParticipants())) {
            if (!participant.alwaysActive() && participant.sessionPlayer().isEmpty()) {
                this.removeParticipant(participant);
            }
        }

        this.getOverworld().getPlayers().forEach(p -> {
            if (this.teamManager.getPlayerAsParticipant(p) == null && !SlattBroadcasters.isBroadcaster(p.getUniqueId())) {
                this.teamManager.addMemberToTeam(new BingoPlayer(p, this), "auto");
            }
        });
    }

    private static Component name(BingoParticipant participant) {
        return Component.empty().append(SlattUi.bold(participant.getName(), participant.getTeam() == null ? SlattUi.TEXT : participant.getTeam().getColor()));
    }

    public void removeParticipant(@NonNull BingoParticipant player) {
        this.teamManager.removeMemberFromTeam(player);
    }

    public void handleGameEnded(BingoEndedEvent event) {
        this.phase = new PostGamePhase(this, this.config.getOptionValue(BingoOptions.GAME_RESTART_TIME));
        this.phase.setup();
    }

    public void handleSettingsUpdated(BingoSettingsUpdatedEvent event) {
        this.phase.handleSettingsUpdated(event);
        this.teamManager.handleSettingsUpdated(event);
    }

    public void handlePlaySoundEvent(BingoPlaySoundEvent event) {
        this.playSound(Sound.sound().type(event.getSound()).volume(event.getLoudness()).pitch(event.getPitch()).build());
    }

    public void addPlayer(Player player) {
        PlayerJoinedSessionWorldEvent joinedWorldEvent = new PlayerJoinedSessionWorldEvent(player, this);
        Bukkit.getPluginManager().callEvent(joinedWorldEvent);
        BingoReloaded.sendResourcePack(player);
    }

    public void removePlayer(Player player) {
        PlayerLeftSessionWorldEvent leftWorldEvent = new PlayerLeftSessionWorldEvent(player, this);
        Bukkit.getPluginManager().callEvent(leftWorldEvent);
    }

    public void handlePlayerDropItem(PlayerDropItemEvent dropEvent) {
        // 任务卡、规则卡等由 SlattLockedItems 拦住
        if (PlayerKit.WAND_ITEM.isCompareKeyEqual(dropEvent.getItemDrop().getItemStack())
            || this.phase instanceof BingoGame game && game.isFrozen(dropEvent.getPlayer())) {
            dropEvent.setCancelled(true);
        }
    }

    public void handlePlayerJoinedSessionWorld(PlayerJoinedSessionWorldEvent event) {
        BingoReloaded.scheduleTask(t -> {
            // 进服后马上又断开的，由离开的处理来收尾
            if (!event.getPlayer().isOnline()) {
                return;
            }

            this.teamManager.handlePlayerJoinedSessionWorld(event);
            this.phase.handlePlayerJoinedSessionWorld(event);
            if (this.isRunning()) {
                if (this.teamManager.getPlayerAsParticipant(event.getPlayer()) instanceof BingoParticipant participant) {
                    this.sendMessage(name(participant).append(SlattUi.text(" 回来了。", SlattUi.GOOD)));
                }

                this.scoreboard.addPlayer(event.getPlayer());
            }

            this.teamDisplay.update();
        });
    }

    public void handlePlayerLeftSessionWorld(PlayerLeftSessionWorldEvent event) {
        this.teamDisplay.clearTeamsForPlayer(event.getPlayer());
        BingoReloaded.scheduleTask(
            t -> {
                this.teamManager.handlePlayerLeftSessionWorld(event);
                this.phase.handlePlayerLeftSessionWorld(event);
                Player player = event.getPlayer();
                player.clearActivePotionEffects();
                if (this.isRunning()) {
                    BingoMessage.LEAVE.sendToAudience(event.getPlayer());
                }

                this.scoreboard.removePlayer(player);
                this.teamDisplay.update();
                if (this.phase instanceof BingoGame game && !player.isOnline() && this.teamManager.getPlayerAsParticipant(player) instanceof BingoParticipant participant) {
                    boolean points = game.getSettings().mode() == BingoGamemode.REGULAR;
                    this.sendMessage(
                        name(participant).append(SlattUi.text(points ? " 掉线了，60 秒内回来不扣分。" : " 掉线了，回来可以接着打。", SlattUi.MUTED))
                    );
                }

                this.checkAbandoned();
            }
        );
    }

    /** 场上还有人在线、没被淘汰的队伍。 */
    private List<BingoTeam> teamsInPlay() {
        return this.teamManager
            .getActiveTeams()
            .getTeams()
            .stream()
            .filter(t -> !t.outOfTheGame && t.getMembers().stream().anyMatch(p -> p.alwaysActive() || p.sessionPlayer().isPresent()))
            .toList();
    }

    /** 对手全部离开时开始倒数，60 秒内没人回来就结束对局，留下的队伍获胜。 */
    private void checkAbandoned() {
        if (!this.config.getOptionValue(BingoOptions.END_GAME_WITHOUT_TEAMS)
            || !(this.phase instanceof BingoGame game)
            || game.hasEnded()
            || this.abandonTask != null
            || this.teamsInPlay().size() > 1) {
            return;
        }

        int seconds = (int)(SlattItemWatcher.OFFLINE_GRACE_MILLIS / 1000L);
        this.sendMessage(SlattUi.text("场上没有对手了，" + seconds + " 秒内没人回来，本局就结束。", SlattUi.ORANGE));
        this.abandonTask = Bukkit.getScheduler().runTaskTimer(BingoReloaded.getInstance(), new Runnable() {
            private int left = seconds;

            @Override
            public void run() {
                BingoSession session = BingoSession.this;
                List<BingoTeam> teams = session.teamsInPlay();
                if (session.phase != game || game.hasEnded()) {
                    session.stopAbandonTask();
                } else if (teams.size() > 1) {
                    session.stopAbandonTask();
                    session.sendMessage(SlattUi.text("对手回来了，比赛继续。", SlattUi.GOOD));
                } else if (!game.isPaused() && --this.left <= 0) {
                    session.stopAbandonTask();
                    ConsoleMessenger.log(
                        Component.text("Ending game because there is no competition anymore.").color(NamedTextColor.LIGHT_PURPLE),
                        Component.text(session.worlds.worldName())
                    );
                    if (teams.isEmpty()) {
                        session.endGame();
                    } else {
                        session.sendMessage(SlattUi.text("对手没有回来，本局结束。", SlattUi.ORANGE));
                        game.bingo(teams.getFirst());
                    }
                } else if (!game.isPaused() && (this.left == 30 || this.left == 10)) {
                    session.sendMessage(SlattUi.text("还有 " + this.left + " 秒，对手不回来本局就结束。", SlattUi.ORANGE));
                }
            }
        }, 20L, 20L);
    }

    private void stopAbandonTask() {
        if (this.abandonTask != null) {
            this.abandonTask.cancel();
            this.abandonTask = null;
        }
    }

    /** 主动退出或被移出。对局中身上的东西留在原地给队友捡，本人变成旁观。 */
    public void withdraw(BingoParticipant participant) {
        Player player = participant.sessionPlayer().orElse(null);
        if (this.isRunning() && player != null) {
            player.closeInventory();

            for (ItemStack stack : player.getInventory().getContents()) {
                if (stack != null && !stack.getType().isAir() && !SlattItemWatcher.isKitItem(stack)) {
                    player.getWorld().dropItemNaturally(player.getLocation(), stack);
                }
            }

            player.getInventory().clear();
            player.setGameMode(GameMode.SPECTATOR);
            player.sendMessage(SlattUi.text("你退出了这一局，现在是旁观。", SlattUi.MUTED));
        }

        this.removeParticipant(participant);
    }

    public void handleParticipantJoinedTeam(ParticipantJoinedTeamEvent event) {
        this.phase.handleParticipantJoinedTeam(event);
        this.teamDisplay.update();
    }

    public void handleParticipantLeftTeam(ParticipantLeftTeamEvent event) {
        this.phase.handleParticipantLeftTeam(event);
        this.teamDisplay.update();
        this.checkAbandoned();
    }

    public void handlePlayerPortalEvent(PlayerPortalEvent event) {
        World origin = event.getFrom().getWorld();
        World target = event.getTo().getWorld();
        Location targetlocation = event.getTo();
        if (origin.getUID().equals(this.worlds.overworldId())) {
            if (target.getEnvironment() == Environment.NETHER) {
                targetlocation.setWorld(this.worlds.getNetherWorld());
            } else if (target.getEnvironment() == Environment.THE_END) {
                targetlocation.setWorld(this.worlds.getEndWorld());
            } else {
                ConsoleMessenger.bug("Could not catch player going through portal", this);
            }
        } else if (origin.getUID().equals(this.worlds.netherId())) {
            targetlocation.setWorld(this.worlds.getOverworld());
        } else if (origin.getUID().equals(this.worlds.endId())) {
            if (target.getEnvironment() == Environment.NORMAL) {
                targetlocation.setWorld(this.worlds.getOverworld());
            } else if (target.getEnvironment() == Environment.THE_END) {
                targetlocation.setWorld(this.worlds.getEndWorld());
            } else {
                ConsoleMessenger.bug("Could not catch player going through portal", this);
            }
        }

        event.setTo(targetlocation);
    }

    public void handlePlayerBlockBreak(BlockBreakEvent event) {
        if (this.phase instanceof BingoGame game && game.isFrozen(event.getPlayer())) {
            event.setCancelled(true);
            return;
        }

        if (!this.isRunning() && this.config.getOptionValue(BingoOptions.PREVENT_PLAYER_GRIEFING) && !event.getPlayer().hasPermission("bingo.admin")) {
            event.setCancelled(true);
            BingoMessage.NO_GRIEFING.sendToAudience(event.getPlayer());
        }
    }

    public void handlePlayerBlockPlace(BlockPlaceEvent event) {
        if (this.phase instanceof BingoGame game && game.isFrozen(event.getPlayer())) {
            event.setCancelled(true);
            return;
        }

        if (!this.isRunning() && this.config.getOptionValue(BingoOptions.PREVENT_PLAYER_GRIEFING) && !event.getPlayer().hasPermission("bingo.admin")) {
            event.setCancelled(true);
            BingoMessage.NO_GRIEFING.sendToAudience(event.getPlayer());
        }
    }

    public MenuBoard getMenuBoard() {
        return this.menuBoard;
    }

    public String getWorldName() {
        return this.worlds.worldName();
    }

    public World getOverworld() {
        return this.worlds.getOverworld();
    }

    public boolean ownsWorld(@NotNull World world) {
        if (this.worlds.hasWorld(world.getUID())) {
            return true;
        } else {
            String lobbyName = this.config.getOptionValue(BingoOptions.SLATT_LOBBY_WORLD);
            return lobbyName != null && world.getName().equals(lobbyName);
        }
    }

    private BingoSettingsBuilder determineSettingsByVote(PregameLobby lobby) {
        if (!this.config.getOptionValue(BingoOptions.USE_VOTE_SYSTEM)) {
            return null;
        } else {
            VoteTicket voteResult = VoteTicket.getVoteResult(lobby.getAllVotes());
            if (voteResult.isEmpty()) {
                return null;
            } else {
                BingoSettingsBuilder result = this.settingsBuilder.applyVoteResult(voteResult);
                Consumer<VoteCategory<?>> sendVoteMessage = category -> BingoMessage.VOTE_WON
                        .sendToAudience(this, category.asComponent(), category.getValueComponent(voteResult.getVote(category)).decorate(TextDecoration.BOLD));
                this.sendMessage(Component.text(" "));
                if (voteResult.containsCategory(VoteTicket.CATEGORY_GAMEMODE)) {
                    sendVoteMessage.accept(VoteTicket.CATEGORY_GAMEMODE);
                }

                if (voteResult.containsCategory(VoteTicket.CATEGORY_KIT)) {
                    sendVoteMessage.accept(VoteTicket.CATEGORY_KIT);
                }

                if (voteResult.containsCategory(VoteTicket.CATEGORY_CARD)) {
                    sendVoteMessage.accept(VoteTicket.CATEGORY_CARD);
                }

                if (voteResult.containsCategory(VoteTicket.CATEGORY_CARDSIZE)) {
                    sendVoteMessage.accept(VoteTicket.CATEGORY_CARDSIZE);
                }

                this.sendMessage(Component.text(" "));
                return result;
            }
        }
    }

    public boolean hasPlayer(@NotNull Player p) {
        return this.ownsWorld(p.getWorld());
    }

    @Nullable
    public GamePhase getPhase() {
        return this.phase;
    }

    public void destroy() {
        this.scoreboard.removeAllPlayers();
        this.stopAbandonTask();
        if (this.phase != null && !this.isRunning()) {
            this.phase.end();
        }

        this.teamDisplay.reset();
    }

    public Set<Player> getPlayersInWorld() {
        return this.worlds.getPlayers();
    }

    @NotNull
    @Override
    public Iterable<? extends Audience> audiences() {
        // 公告也发给在场内旁观的人，直播成员要能看到得分和丢失提示
        Set<BingoParticipant> participants = this.teamManager.getParticipants();
        List<Audience> all = new ArrayList<>(participants);

        for (Player player : this.worlds.getPlayers()) {
            if (participants.stream().noneMatch(p -> p.getId().equals(player.getUniqueId()))) {
                all.add(player);
            }
        }

        return all;
    }
}
