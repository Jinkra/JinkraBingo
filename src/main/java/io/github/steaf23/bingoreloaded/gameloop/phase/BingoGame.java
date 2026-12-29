package io.github.steaf23.bingoreloaded.gameloop.phase;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.cards.CardFactory;
import io.github.steaf23.bingoreloaded.cards.LockoutTaskCard;
import io.github.steaf23.bingoreloaded.cards.TaskCard;
import io.github.steaf23.bingoreloaded.data.BingoCardData;
import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.data.BingoStatType;
import io.github.steaf23.bingoreloaded.data.config.BingoConfigurationData;
import io.github.steaf23.bingoreloaded.data.config.BingoOptions;
import io.github.steaf23.bingoreloaded.event.BingoDeathmatchTaskCompletedEvent;
import io.github.steaf23.bingoreloaded.event.BingoEndedEvent;
import io.github.steaf23.bingoreloaded.event.BingoPlaySoundEvent;
import io.github.steaf23.bingoreloaded.event.BingoSettingsUpdatedEvent;
import io.github.steaf23.bingoreloaded.event.BingoStartedEvent;
import io.github.steaf23.bingoreloaded.event.BingoTaskProgressCompletedEvent;
import io.github.steaf23.bingoreloaded.event.CountdownTimerFinishedEvent;
import io.github.steaf23.bingoreloaded.event.ParticipantJoinedTeamEvent;
import io.github.steaf23.bingoreloaded.event.ParticipantLeftTeamEvent;
import io.github.steaf23.bingoreloaded.event.PlayerJoinedSessionWorldEvent;
import io.github.steaf23.bingoreloaded.event.PlayerLeftSessionWorldEvent;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.gui.hud.BingoGameHUDGroup;
import io.github.steaf23.bingoreloaded.gui.inventory.EffectOptionFlags;
import io.github.steaf23.bingoreloaded.gui.inventory.card.GenericCardMenu;
import io.github.steaf23.bingoreloaded.gui.map.BingoCardMapRenderer;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.BingoPlayer;
import io.github.steaf23.bingoreloaded.player.PlayerRespawnManager;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.player.team.TeamManager;
import io.github.steaf23.bingoreloaded.settings.BingoGamemode;
import io.github.steaf23.bingoreloaded.settings.BingoSettings;
import io.github.steaf23.bingoreloaded.settings.PlayerKit;
import io.github.steaf23.bingoreloaded.slatt.SlattBroadcasters;
import io.github.steaf23.bingoreloaded.slatt.SlattItemWatcher;
import io.github.steaf23.bingoreloaded.slatt.SlattScoring;
import io.github.steaf23.bingoreloaded.slatt.SlattSpawns;
import io.github.steaf23.bingoreloaded.slatt.SlattTeams;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import io.github.steaf23.bingoreloaded.tasks.data.ItemTask;
import io.github.steaf23.bingoreloaded.tasks.tracker.TaskProgressTracker;
import io.github.steaf23.bingoreloaded.util.ActionBarManager;
import io.github.steaf23.bingoreloaded.util.BingoPlayerSender;
import io.github.steaf23.bingoreloaded.util.MaterialHelper;
import io.github.steaf23.bingoreloaded.util.timer.CountdownTimer;
import io.github.steaf23.bingoreloaded.util.timer.CounterTimer;
import io.github.steaf23.bingoreloaded.util.timer.GameTimer;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.inventory.ItemStack;
import org.bukkit.map.MapRenderer;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.jetbrains.annotations.NotNull;

public class BingoGame implements GamePhase {
    private final BingoSession session;
    private final BingoSettings settings;
    private final BingoGameHUDGroup scoreboard;
    private final TeamManager teamManager;
    private final PlayerRespawnManager respawnManager;
    private final TaskProgressTracker progressTracker;
    private final BingoConfigurationData config;
    private GameTimer timer;
    private CountdownTimer startingTimer;
    private boolean gameStarted;
    private final ActionBarManager actionBarManager;
    private final SlattScoring scoring;
    private final Random slattDeathDropRandom = new Random();
    private final Map<UUID, Location> playerSpawnPoints;
    private GameTask deathMatchTask;
    private BukkitTask itemWatcherTask;
    Map<BingoTeam, BingoCardMapRenderer> renderers = new HashMap<>();

    public BingoGame(@NotNull BingoSession session, @NotNull BingoSettings settings, @NotNull BingoConfigurationData config) {
        this.session = session;
        this.config = config;
        this.teamManager = session.teamManager;
        this.scoreboard = session.scoreboard;
        this.settings = settings;
        this.actionBarManager = new ActionBarManager(session);
        this.progressTracker = new TaskProgressTracker(this);
        this.respawnManager = new PlayerRespawnManager(BingoReloaded.getInstance(), config.getOptionValue(BingoOptions.TELEPORT_AFTER_DEATH_PERIOD));
        this.playerSpawnPoints = new HashMap<>();
        this.scoring = new SlattScoring(config.getOptionValue(BingoOptions.SLATT_WIN_SCORE));
        session.setScoring(this.scoring);
    }

    private boolean usesPointScoring() {
        return this.settings.mode() == BingoGamemode.REGULAR;
    }

    public SlattScoring getScoring() {
        return this.scoring;
    }

    private void start() {
        this.gameStarted = false;
        if (this.settings.useCountdown()) {
            this.timer = new CountdownTimer(this.settings.countdownDuration() * 60, 300, 60, this.session);
        } else {
            this.timer = new CounterTimer();
        }

        this.timer.addNotifier(time -> {
            Component timerMessage = this.timer.getTimeDisplayMessage(false);
            this.actionBarManager.requestMessage(p -> timerMessage, 0);
            this.actionBarManager.update();
            this.getProgressTracker().updateStatisticProgress();
            this.scoreboard.updateVisible();
        });
        this.deathMatchTask = null;
        World world = this.session.getOverworld();
        if (world != null) {
            world.setStorm(false);
            world.setTime(1000L);
            boolean useAdvancements = !BingoReloaded.areAdvancementsDisabled() && !this.config.getOptionValue(BingoOptions.DISABLE_ADVANCEMENTS);
            GameTask.TaskDisplayMode displayMode = this.config.getOptionValue(BingoOptions.SHOW_ADVANCEMENT_ITEMS)
                ? GameTask.TaskDisplayMode.NON_ITEMS_UNIQUE
                : GameTask.TaskDisplayMode.NON_ITEMS_SIMILAR;
            Set<TaskCard> uniqueCards = CardFactory.generateCardsForGame(
                this, this.session.getMenuBoard(), useAdvancements, !this.config.getOptionValue(BingoOptions.DISABLE_STATISTICS), displayMode
            );
            if (this.scoring != null) {
                for (BingoTeam team : this.getTeamManager().getActiveTeams().getTeams()) {
                    Optional<TaskCard> card = team.getCard();
                    if (card.isPresent() && card.get().getMenu() instanceof GenericCardMenu genericMenu) {
                        genericMenu.setSlattContext(this.scoring, this.session);
                    }
                }
            }

            if (this.config.getOptionValue(BingoOptions.USE_MAP_RENDERER)) {
                this.getTeamManager()
                    .getActiveTeams()
                    .forEach(
                        t -> {
                            Optional<TaskCard> cardx = t.getCard();
                            cardx.ifPresentOrElse(
                                c -> {
                                    BingoCardMapRenderer renderer = new BingoCardMapRenderer(BingoReloaded.getInstance(), c, t);
                                    if (this.scoring != null) {
                                        renderer.setSlattContext(this.scoring);
                                    }

                                    this.renderers.put(t, renderer);
                                },
                                () -> ConsoleMessenger.bug(
                                        "Could not generate card for team " + PlainTextComponentSerializer.plainText().serialize(t.getColoredName()), this
                                    )
                            );
                        }
                    );
            }

            BingoMessage.GIVE_CARDS.sendToAudience(this.session);
            this.teleportPlayersToStart(world);
            Component hoverMessage = Component.text()
                .append(BingoMessage.OPTIONS_GAMEMODE.asPhrase())
                .append(Component.text(": "))
                .append(this.settings.mode().asComponent())
                .append(Component.text(" "))
                .append(this.settings.size().asComponent())
                .append(Component.text("\n"))
                .append(BingoMessage.OPTIONS_KIT.asPhrase())
                .append(Component.text(": "))
                .append(this.settings.kit().getDisplayName())
                .append(Component.text("\n"))
                .append(BingoMessage.OPTIONS_EFFECTS.asPhrase())
                .append(Component.text(": \n"))
                .append(Component.join(JoinConfiguration.separator(Component.text("\n")), EffectOptionFlags.effectsToText(this.settings.effects())))
                .append(Component.text("\n"))
                .append(
                    BingoMessage.DURATION
                        .asPhrase(
                            (Component)(this.settings.useCountdown()
                                ? GameTimer.getTimeAsComponent((long)this.settings.countdownDuration() * 60L)
                                : Component.text("∞"))
                        )
                )
                .build();
            BingoPlayerSender.sendMessage(
                BingoMessage.createHoverCommandMessage(
                    Component.empty(), BingoMessage.SETTINGS_HOVER.asPhrase(), HoverEvent.showText(hoverMessage), Component.empty(), ""
                ),
                this.session
            );
            this.getTeamManager().getParticipants().forEach(p -> {
                if (p.sessionPlayer().isPresent()) {
                    Player player = p.sessionPlayer().get();
                    p.giveKit(this.settings.kit());
                    this.returnCardToPlayer(this.settings.kit().getCardSlot(), p, this.renderers.get(p.getTeam()));
                    player.setLevel(0);
                    player.setExp(0.0F);
                    player.setHealth(player.getMaxHealth());
                    player.setFoodLevel(20);
                    this.scoreboard.addPlayer(player);
                } else if (!p.alwaysActive()) {
                    this.session.removeParticipant(p);
                }
            });

            for (TaskCard card : uniqueCards) {
                card.getTasks().forEach(t -> this.getProgressTracker().startTrackingTask(t));
            }

            this.scoreboard.setup(this.settings);
            BingoStartedEvent event = new BingoStartedEvent(this.session);
            Bukkit.getPluginManager().callEvent(event);
            this.startingTimer = new CountdownTimer(Math.max(1, this.config.getOptionValue(BingoOptions.STARTING_COUNTDOWN_TIME)), 6, 3, this.session);
            this.startingTimer
                .addNotifier(
                    time -> {
                        Component timeComponent = Component.text(time);
                        if (time == 0L) {
                            timeComponent = ((TextComponent)Component.text("GO").color(NamedTextColor.GREEN)).decorate(TextDecoration.BOLD);
                            BingoPlayerSender.sendTitle(timeComponent, this.session);
                        }

                        TextColor color = NamedTextColor.WHITE;
                        float pitch;
                        if (time <= (long)this.startingTimer.lowThreshold) {
                            pitch = 1.414214F;
                            color = NamedTextColor.RED;
                        } else if (time <= (long)this.startingTimer.medThreshold) {
                            pitch = 1.059463F;
                            color = NamedTextColor.GOLD;
                        } else {
                            pitch = 0.890899F;
                        }

                        BingoPlayerSender.sendTitle(timeComponent.color(color), this.session);
                        if (time <= (long)this.startingTimer.lowThreshold && time > 0L) {
                            BingoPlaySoundEvent soundEvent = new BingoPlaySoundEvent(
                                this.session, Sound.BLOCK_NOTE_BLOCK_BIT, 1.2F - (float)time.longValue() / 10.0F + 0.2F, pitch
                            );
                            BingoPlaySoundEvent soundEvent2 = new BingoPlaySoundEvent(
                                this.session, Sound.BLOCK_NOTE_BLOCK_PLING, 1.2F - (float)time.longValue() / 10.0F + 0.2F, pitch
                            );
                            Bukkit.getPluginManager().callEvent(soundEvent);
                            Bukkit.getPluginManager().callEvent(soundEvent2);
                        }
                    }
                );
            BingoReloaded.scheduleTask(task -> this.startingTimer.start(), 20L);
            this.startItemWatcher();
            this.bringBroadcastersToArena();
        }
    }

    private void bringBroadcastersToArena() {
        if (this.session != null && this.session.getOverworld() != null) {
            for (UUID broadcasterId : SlattBroadcasters.all()) {
                Player player = Bukkit.getPlayer(broadcasterId);
                if (player != null && player.isOnline()) {
                    player.teleport(this.session.getOverworld().getSpawnLocation());
                    player.sendMessage(Component.text("游戏已开始，已将你传送进竞技场。").color(NamedTextColor.GRAY));
                }
            }
        }
    }

    private void startItemWatcher() {
        if (this.usesPointScoring()) {
            this.itemWatcherTask = Bukkit.getScheduler()
                .runTaskTimer(
                    BingoReloaded.getInstance(),
                    () -> {
                        for (BingoTeam team : this.getTeamManager().getActiveTeams().getTeams()) {
                            for (Material lost : SlattItemWatcher.syncTeam(team, this.scoring, this.getGameTime())) {
                                this.announceItemLost(team, lost);
                            }

                            TaskCard card = team.getCard().orElse(null);
                            if (card != null) {
                                SlattScoring.LineAward award = this.scoring.awardNewLines(team, card);
                                if (award.lineCount() > 0) {
                                    this.announceLineBonus(team, award);
                                }

                                card.getMenu().updateTasks(card.getTasks());
                            }

                            if (this.scoring.hasReachedWinScore(team)) {
                                this.session
                                    .sendMessage(
                                        Component.text()
                                            .append(team.getColoredName())
                                            .append(
                                                ((TextComponent)Component.text(" 达到 " + this.scoring.getWinScore() + " 分，获得胜利！").color(NamedTextColor.GOLD))
                                                    .decorate(TextDecoration.BOLD)
                                            )
                                            .build()
                                    );
                                this.bingo(team);
                                return;
                            }
                        }

                        this.scoreboard.updateTeamScores();
                    },
                    20L,
                    20L
                );
        }
    }

    private void announceItemLost(BingoTeam team, Material material) {
        Component detail = Component.text()
            .append(team.getColoredName())
            .append(Component.text(" 的 ").color(NamedTextColor.RED))
            .append(Component.translatable(material.translationKey()).color(NamedTextColor.YELLOW))
            .append(Component.text(" 已不在队伍内任何玩家身上，扣 1 分！").color(NamedTextColor.RED))
            .build();
        this.session.sendMessage(detail);
    }

    public boolean hasStarted() {
        return this.gameStarted;
    }

    public void end(@Nullable BingoTeam winningTeam) {
        if (this.itemWatcherTask != null) {
            this.itemWatcherTask.cancel();
            this.itemWatcherTask = null;
        }

        if (this.startingTimer != null) {
            this.startingTimer.stop();
        } else {
            ConsoleMessenger.bug(
                "Could not stop the starting timer. This means something bad happened when ending a game, reload the plugin to continue without problems", this
            );
        }

        BingoPlayerSender.sendMessage(this.timer.getTimeDisplayMessage(false), this.session);
        this.timer.stop();
        if (!this.config.getOptionValue(BingoOptions.KEEP_SCOREBOARD_VISIBLE)) {
            this.scoreboard.setup(this.settings);
        }

        this.getTeamManager().getParticipants().forEach(p -> {
            p.takeEffects(false);
            p.sessionPlayer().ifPresent(player -> {
                int tasksCompleted = p.getAmountOfTaskCompleted();
                if (tasksCompleted > BingoReloaded.getPlayerStat(player, BingoStatType.RECORD_TASKS)) {
                    BingoReloaded.setPlayerStat(player, BingoStatType.RECORD_TASKS, tasksCompleted);
                }
            });
        });
        BingoPlaySoundEvent soundEvent = new BingoPlaySoundEvent(this.session, Sound.ENTITY_LIGHTNING_BOLT_THUNDER);
        Bukkit.getPluginManager().callEvent(soundEvent);
        String command = this.config.getOptionValue(BingoOptions.SEND_COMMAND_AFTER_GAME_ENDS);
        if (!command.isEmpty()) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
        }

        this.session.sendMessage(Component.text(" "));
        if (this.usesPointScoring()) {
            this.announceLeaderboard();
            this.session.sendMessage(Component.text(" "));
        }

        BingoEndedEvent event = new BingoEndedEvent(this.getGameTime(), winningTeam, this.session);
        Bukkit.getPluginManager().callEvent(event);
    }

    private void announceLineBonus(BingoTeam team, SlattScoring.LineAward award) {
        String lineWord = award.lineCount() == 1 ? "一条连线" : award.lineCount() + " 条连线";
        this.session
            .sendMessage(
                Component.text()
                    .append(team.getColoredName())
                    .append(
                        ((TextComponent)Component.text(" 完成 " + lineWord + "，额外 +" + award.bonusTotal() + " 分！").color(NamedTextColor.LIGHT_PURPLE))
                            .decorate(TextDecoration.BOLD)
                    )
                    .build()
            );
        BingoPlaySoundEvent bonusSound = new BingoPlaySoundEvent(this.session, Sound.ENTITY_PLAYER_LEVELUP, 1.0F, 1.2F);
        Bukkit.getPluginManager().callEvent(bonusSound);
    }

    private void announceLeaderboard() {
        this.session.sendMessage(((TextComponent)Component.text("——— 积分榜 ———").color(NamedTextColor.GOLD)).decorate(TextDecoration.BOLD));
        int rank = 1;

        for (BingoTeam team : this.scoring.sortedByPoints(this.getTeamManager().getActiveTeams())) {
            if (!team.getMembers().isEmpty()) {
                this.session
                    .sendMessage(
                        Component.text()
                            .append(Component.text(" " + rank + ". ").color(NamedTextColor.YELLOW))
                            .append(team.getColoredName())
                            .append(Component.text(" —— " + this.scoring.getPoints(team) + " 分").color(NamedTextColor.WHITE))
                            .append(Component.text("  (" + String.join(", ", team.getMemberNames()) + ")").color(NamedTextColor.GRAY))
                            .build()
                    );
                rank++;
            }
        }

        this.session.sendMessage(Component.text("———————————").color(NamedTextColor.GOLD));
    }

    public void bingo(@NotNull BingoTeam team) {
        BingoMessage.BINGO.sendToAudience(this.session, team.getColoredName());

        for (BingoParticipant p : this.getTeamManager().getParticipants()) {
            if (!p.sessionPlayer().isEmpty()) {
                Player player = p.sessionPlayer().get();
                if (team.equals(p.getTeam())) {
                    BingoReloaded.incrementPlayerStat(player, BingoStatType.WINS);
                } else {
                    BingoReloaded.incrementPlayerStat(player, BingoStatType.LOSSES);
                }
            }
        }

        BingoPlaySoundEvent event = new BingoPlaySoundEvent(this.session, Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.75F, 1.0F);
        Bukkit.getPluginManager().callEvent(event);
        this.end(team);
    }

    public long getGameTime() {
        return this.timer != null ? this.timer.getTime() : 0L;
    }

    public BingoSettings getSettings() {
        return this.settings;
    }

    public BingoConfigurationData getConfig() {
        return this.config;
    }

    public TeamManager getTeamManager() {
        return this.teamManager;
    }

    public GameTimer getTimer() {
        return this.timer;
    }

    public ActionBarManager getActionBar() {
        return this.actionBarManager;
    }

    public void returnCardToPlayer(int cardSlot, BingoParticipant participant, @Nullable MapRenderer cardRenderer) {
        if (!participant.sessionPlayer().isEmpty()) {
            participant.giveBingoCard(cardSlot, cardRenderer);
            participant.sessionPlayer().get().setGameMode(GameMode.SURVIVAL);
            BingoReloaded.scheduleTask(task -> participant.giveEffects(this.settings.effects(), this.config.getOptionValue(BingoOptions.GRACE_PERIOD)), 20L);
        }
    }

    public void startDeathMatch(int seconds) {
        BingoMessage.DEATHMATCH_START.sendToAudience(this.session);
        BingoPlaySoundEvent soundEvent = new BingoPlaySoundEvent(this.session, Sound.ENTITY_PARROT_IMITATE_GHAST);
        Bukkit.getPluginManager().callEvent(soundEvent);
        this.startDeathMatchRecurse(seconds);
    }

    private void startDeathMatchRecurse(int countdown) {
        if (countdown == 0) {
            this.deathMatchTask = new GameTask(new BingoCardData().getRandomItemTask(this.settings.card()), GameTask.TaskDisplayMode.NON_ITEMS_UNIQUE);
            BingoPlayerSender.sendTitle(
                ((TextComponent)Component.text("GO").color(NamedTextColor.GOLD)).decorate(TextDecoration.BOLD),
                BingoMessage.DEATHMATCH_SEARCH.asPhrase().color(NamedTextColor.DARK_PURPLE).decorate(TextDecoration.ITALIC),
                this.session
            );

            for (BingoParticipant p : this.getTeamManager().getParticipants()) {
                if (!p.sessionPlayer().isEmpty()) {
                    p.showDeathMatchTask(this.deathMatchTask);
                }
            }

            BingoPlaySoundEvent event = new BingoPlaySoundEvent(this.session, Sound.ENTITY_GHAST_SHOOT);
            Bukkit.getPluginManager().callEvent(event);
        } else {
            Component countdownComponent = Component.text(countdown);

            NamedTextColor color = switch (countdown) {
                case 1 -> NamedTextColor.RED;
                case 2 -> NamedTextColor.GOLD;
                default -> NamedTextColor.GREEN;
            };
            BingoPlayerSender.sendTitle(countdownComponent.color(color), this.session);
            BingoPlayerSender.sendMessage(countdownComponent.color(color), this.session);
            BingoReloaded.scheduleTask(task -> this.startDeathMatchRecurse(countdown - 1), 20L);
        }
    }

    public void teleportPlayerAfterDeath(Player player) {
        if (player != null) {
            this.respawnManager
                .removeDeadPlayer(player.getUniqueId())
                .ifPresentOrElse(
                    location -> player.teleport(location, TeleportCause.PLUGIN), () -> BingoMessage.RESPAWN_EXPIRED.sendToAudience(player, NamedTextColor.RED)
                );
        }
    }

    public static void spawnPlatform(Location platformLocation, int size, boolean clearArea) {
        for (int x = -size; x < size + 1; x++) {
            for (int z = -size; z < size + 1; z++) {
                Location blockLoc = platformLocation.clone();
                blockLoc.setX((double)(blockLoc.getBlockX() + x));
                blockLoc.setZ((double)(blockLoc.getBlockZ() + z));
                if (!platformLocation.getWorld().getType(blockLoc).isSolid()) {
                    platformLocation.getWorld().setType(blockLoc, Material.WHITE_STAINED_GLASS);
                }
            }
        }

        if (clearArea) {
            for (int y = 1; y < 6; y++) {
                for (int x = -size; x < size + 1; x++) {
                    for (int zx = -size; zx < size + 1; zx++) {
                        platformLocation.getWorld()
                            .setType(platformLocation.getBlockX() + x, platformLocation.getBlockY() + y, platformLocation.getBlockZ() + zx, Material.AIR);
                    }
                }
            }
        }
    }

    public static void removePlatform(Location platformLocation, int size) {
        for (int x = -size; x < size + 1; x++) {
            for (int z = -size; z < size + 1; z++) {
                Location blockLoc = platformLocation.clone();
                blockLoc.setX((double)(blockLoc.getBlockX() + x));
                blockLoc.setZ((double)(blockLoc.getBlockZ() + z));
                if (platformLocation.getWorld().getType(blockLoc) == Material.WHITE_STAINED_GLASS) {
                    platformLocation.getWorld().setType(blockLoc, Material.AIR);
                }
            }
        }
    }

    private void teleportPlayersToStart(World world) {
        int gracePeriod = this.config.getOptionValue(BingoOptions.GRACE_PERIOD);
        switch ((BingoOptions.PlayerTeleportStrategy)this.config.getOptionValue(BingoOptions.PLAYER_TELEPORT_STRATEGY)) {
            case ALONE:
                for (BingoParticipant p : this.getTeamManager().getParticipants()) {
                    Location platformLocation = this.getRandomSpawnLocation(world);
                    if (!this.getTeamManager().getParticipants().isEmpty()) {
                        spawnPlatform(platformLocation.clone(), 5, true);
                        BingoReloaded.scheduleTask(task -> removePlatform(platformLocation, 5), (long)Math.max(0, gracePeriod - 5) * 20L);
                    }

                    this.teleportPlayerToStart(p, platformLocation, 5);
                }
                break;
            case TEAM:
                Location gridCenter = this.getRandomSpawnLocation(world);

                for (BingoTeam t : this.getTeamManager().getActiveTeams()) {
                    Location teamLocation = SlattSpawns.spawnFor(gridCenter, SlattTeams.indexOf(t.getIdentifier()));
                    Set<BingoParticipant> players = t.getMembers();
                    if (!players.isEmpty()) {
                        spawnPlatform(teamLocation, 5, true);
                        BingoReloaded.scheduleTask(task -> removePlatform(teamLocation, 5), (long)Math.max(0, gracePeriod - 5) * 20L);
                    }

                    players.forEach(p -> this.teleportPlayerToStart(p, teamLocation, 5));
                }
                break;
            case ALL:
                Location spawnLocation = this.getRandomSpawnLocation(world);
                if (!this.getTeamManager().getParticipants().isEmpty()) {
                    spawnPlatform(spawnLocation, 5, true);
                    BingoReloaded.scheduleTask(task -> removePlatform(spawnLocation, 5), (long)Math.max(0, gracePeriod - 5) * 20L);
                }

                Set<BingoParticipant> players = this.getTeamManager().getParticipants();
                players.forEach(p -> this.teleportPlayerToStart(p, spawnLocation, 5));
        }
    }

    private void teleportPlayerToStart(BingoParticipant participant, Location to, int spread) {
        if (!participant.sessionPlayer().isEmpty()) {
            Player player = participant.sessionPlayer().get();
            Vector placement = Vector.getRandom().multiply(spread * 2).add(new Vector(-spread, -spread, -spread));
            Location playerLocation = to.clone().add(placement);
            playerLocation.setY(playerLocation.getY() + 5.0);
            player.teleport(playerLocation, TeleportCause.PLUGIN);
            Location spawnLocation = to.clone().add(0.0, 2.0, 0.0);
            player.setRespawnLocation(spawnLocation, true);
            this.playerSpawnPoints.put(player.getUniqueId(), spawnLocation);
        }
    }

    private Location getRandomSpawnLocation(World world) {
        int teleportMaxDistance = this.config.getOptionValue(BingoOptions.TELEPORT_MAX_DISTANCE);
        Vector position = Vector.getRandom()
            .multiply(teleportMaxDistance * 2)
            .subtract(new Vector(teleportMaxDistance, teleportMaxDistance, teleportMaxDistance));
        Location location = new Location(world, position.getX(), (double)world.getHighestBlockYAt(position.getBlockX(), position.getBlockZ()), position.getZ());

        while (isOceanBiome(world.getBiome(location))) {
            position = Vector.getRandom().multiply(teleportMaxDistance);
            location = new Location(
                world, (double)position.getBlockX(), (double)world.getHighestBlockYAt(position.getBlockX(), position.getBlockZ()), (double)position.getBlockZ()
            );
        }

        return location;
    }

    private static boolean isOceanBiome(Biome biome) {
        return biome == Biome.OCEAN
            || biome == Biome.RIVER
            || biome == Biome.DEEP_COLD_OCEAN
            || biome == Biome.COLD_OCEAN
            || biome == Biome.DEEP_OCEAN
            || biome == Biome.FROZEN_OCEAN
            || biome == Biome.DEEP_FROZEN_OCEAN
            || biome == Biome.LUKEWARM_OCEAN
            || biome == Biome.DEEP_LUKEWARM_OCEAN
            || biome == Biome.WARM_OCEAN;
    }

    public GameTask getDeathMatchTask() {
        return this.deathMatchTask;
    }

    public TaskProgressTracker getProgressTracker() {
        return this.progressTracker;
    }

    public void handleBingoTaskComplete(BingoTaskProgressCompletedEvent event) {
        Component timeString = GameTimer.getTimeAsComponent(this.getGameTime());
        BingoParticipant participant = event.getTask().getCompletedBy().orElse(null);
        if (participant == null) {
            ConsoleMessenger.bug("Task not completed correctly...?", this);
        } else {
            BingoTeam team = participant.getTeam();
            if (team == null) {
                ConsoleMessenger.bug("Player " + participant.getName() + " is not on a team.", this);
            } else {
                BingoMessage.COMPLETED
                    .sendToAudience(
                        this.session,
                        NamedTextColor.AQUA,
                        event.getTask().data.getName(),
                        participant.getDisplayName().color(team.getColor()).decorate(TextDecoration.BOLD),
                        timeString.color(NamedTextColor.WHITE)
                    );
                BingoPlaySoundEvent soundEvent = new BingoPlaySoundEvent(this.session, Sound.ENTITY_EXPERIENCE_ORB_PICKUP);
                Bukkit.getPluginManager().callEvent(soundEvent);
                participant.sessionPlayer().ifPresent(player -> BingoReloaded.incrementPlayerStat(player, BingoStatType.TASKS));
                if (this.usesPointScoring()) {
                    GameTask completedTask = event.getTask();
                    if (completedTask.type == GameTask.TaskType.ITEM) {
                        this.scoring.gainItem(team, ((ItemTask)completedTask.data).material());
                    } else {
                        this.scoring.addPoints(team, 1);
                    }

                    TaskCard teamCard = participant.getCard().orElse(null);
                    if (teamCard != null) {
                        SlattScoring.LineAward award = this.scoring.awardNewLines(team, teamCard);
                        if (award.lineCount() > 0) {
                            this.announceLineBonus(team, award);
                        }
                    }

                    this.scoreboard.updateTeamScores();
                    if (this.scoring.hasReachedWinScore(team)) {
                        this.session
                            .sendMessage(
                                Component.text()
                                    .append(team.getColoredName())
                                    .append(
                                        ((TextComponent)Component.text(" 达到 " + this.scoring.getWinScore() + " 分，获得胜利！").color(NamedTextColor.GOLD))
                                            .decorate(TextDecoration.BOLD)
                                    )
                                    .build()
                            );
                        this.bingo(team);
                    }
                } else {
                    this.scoreboard.updateTeamScores();
                    if (participant.getCard().isPresent() && participant.getCard().get().hasTeamWon(participant.getTeam())) {
                        this.bingo(participant.getTeam());
                    } else {
                        BingoTeam leadingTeam = this.teamManager.getActiveTeams().getLeadingTeam();
                        if (leadingTeam != null) {
                            Optional<TaskCard> card = this.teamManager.getActiveTeams().getLeadingTeam().getCard();
                            if (card.orElse(null) instanceof LockoutTaskCard lockoutCard) {
                                if (this.teamManager.getActiveTeams().getTotalCompleteCount() == lockoutCard.size.fullCardSize) {
                                    this.startDeathMatch(5);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    public void handleDeathmatchTaskComplete(BingoDeathmatchTaskCompletedEvent event) {
        BingoParticipant participant = event.getTask().getCompletedBy().orElse(null);
        if (participant == null) {
            ConsoleMessenger.bug("Task not completed correctly...?", this);
        } else if (participant.getTeam() == null) {
            ConsoleMessenger.bug("Player " + participant.getName() + " completing Deathmatch task is not in a team?", this);
        } else {
            this.bingo(participant.getTeam());
        }
    }

    @Override
    public void handlePlayerInteract(PlayerInteractEvent event) {
        BingoParticipant participant = this.getTeamManager().getPlayerAsParticipant(event.getPlayer());
        if (participant != null && !participant.sessionPlayer().isEmpty()) {
            if (participant.sessionPlayer().get().getGameMode() != GameMode.SPECTATOR) {
                if (event.getItem() != null && !event.getItem().getType().isAir()) {
                    if (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK) {
                        if (PlayerKit.WAND_ITEM.isCompareKeyEqual(event.getItem())) {
                            if (!this.gameStarted) {
                                return;
                            }

                            event.setCancelled(true);
                            ((BingoPlayer)participant)
                                .useGoUpWand(
                                    event.getItem(),
                                    this.config.getOptionValue(BingoOptions.GO_UP_WAND_COOLDOWN),
                                    this.config.getOptionValue(BingoOptions.GO_UP_WAND_DOWN_DISTANCE),
                                    this.config.getOptionValue(BingoOptions.GO_UP_WAND_UP_DISTANCE),
                                    this.config.getOptionValue(BingoOptions.GO_UP_WAND_PLATFORM_LIFETIME)
                                );
                        } else if (PlayerKit.CARD_ITEM.isCompareKeyEqual(event.getItem())) {
                            event.setCancelled(true);
                            participant.showCard(this.deathMatchTask);
                        }
                    }
                }
            }
        }
    }

    public void handleEntityDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player p) {
            BingoParticipant participant = this.getTeamManager().getPlayerAsParticipant(p);
            if (participant != null && !participant.sessionPlayer().isEmpty()) {
                if (this.getTeamManager().getParticipants().contains(participant)) {
                    if (this.config.getOptionValue(BingoOptions.SLATT_PREVENT_FRIENDLY_FIRE)
                        && event instanceof EntityDamageByEntityEvent damageByEntity
                        && damageByEntity.getDamager() instanceof Player damager) {
                        BingoParticipant damagerParticipant = this.getTeamManager().getPlayerAsParticipant(damager);
                        if (damagerParticipant != null && participant.getTeam() != null && participant.getTeam() == damagerParticipant.getTeam()) {
                            event.setCancelled(true);
                            return;
                        }
                    }

                    if (event.getCause() == DamageCause.FALL) {
                        if (this.settings.effects().contains(EffectOptionFlags.NO_FALL_DAMAGE)) {
                            event.setCancelled(true);
                        }
                    }
                }
            }
        }
    }

    public void handlePlayerDeath(PlayerDeathEvent event) {
        BingoParticipant participant = this.getTeamManager().getPlayerAsParticipant(event.getEntity());
        if (participant != null && !participant.sessionPlayer().isEmpty()) {
            if (this.settings.effects().contains(EffectOptionFlags.KEEP_INVENTORY)) {
                event.setKeepInventory(true);
                event.getDrops().clear();
            } else {
                List<ItemStack> drops = event.getDrops();
                if (!drops.isEmpty()) {
                    Collections.shuffle(drops, this.slattDeathDropRandom);
                    int dropCount = Math.min(drops.size(), 1 + this.slattDeathDropRandom.nextInt(2));

                    for (int i = dropCount; i < drops.size(); i++) {
                        drops.get(i).setAmount(0);
                    }
                }
            }

            Location deathCoords = event.getEntity().getLocation();
            if (this.config.getOptionValue(BingoOptions.TELEPORT_AFTER_DEATH)) {
                Arrays.stream(BingoMessage.RESPAWN.convertForPlayer(event.getPlayer()))
                    .reduce(Component::append)
                    .ifPresent(
                        hoverable -> {
                            BingoPlayerSender.sendMessage(
                                BingoMessage.createHoverCommandMessage(Component.empty(), hoverable, null, Component.empty(), "/bingo back"), event.getPlayer()
                            );
                            this.respawnManager.addPlayer(event.getEntity().getUniqueId(), deathCoords);
                        }
                    );
            }
        }
    }

    public void handlePlayerRespawn(PlayerRespawnEvent event) {
        BingoParticipant participant = this.getTeamManager().getPlayerAsParticipant(event.getPlayer());
        if (participant != null && !participant.sessionPlayer().isEmpty()) {
            if (participant instanceof BingoPlayer player) {
                if (!this.settings.effects().contains(EffectOptionFlags.KEEP_INVENTORY)) {
                    this.returnCardToPlayer(this.settings.kit().getCardSlot(), player, this.renderers.get(player.getTeam()));
                    player.giveKit(this.settings.kit());
                } else {
                    player.giveEffects(this.settings.effects(), 0);
                }

                boolean correctRespawnPoint = !event.isBedSpawn() && !event.isAnchorSpawn() && event.getPlayer().getRespawnLocation() == null;
                if (correctRespawnPoint && this.playerSpawnPoints.containsKey(player.getId())) {
                    Location newSpawnLocation = this.playerSpawnPoints.get(player.getId());
                    event.setRespawnLocation(newSpawnLocation);
                    event.getPlayer().setRespawnLocation(newSpawnLocation, true);
                }
            }
        }
    }

    public void handleCountdownFinished(CountdownTimerFinishedEvent event) {
        if (event.getSession().phase().equals(this)) {
            if (event.getTimer() == this.timer) {
                BingoTeam leadingTeam = this.getTeamManager().getActiveTeams().getLeadingTeam();
                if (this.usesPointScoring()) {
                    List<BingoTeam> ranked = this.scoring.sortedByPoints(this.getTeamManager().getActiveTeams());
                    ranked.removeIf(t -> t.getMembers().isEmpty());
                    if (ranked.isEmpty()) {
                        this.end(null);
                    } else if (ranked.size() != 1 && this.scoring.getPoints(ranked.get(0)) <= this.scoring.getPoints(ranked.get(1))) {
                        this.session.sendMessage(Component.text("时间到，最高分出现平分，本局无胜者。").color(NamedTextColor.YELLOW));
                        this.end(null);
                    } else {
                        this.bingo(ranked.get(0));
                    }

                    return;
                }

                Set<BingoTeam> tiedTeams = new HashSet<>();
                tiedTeams.add(leadingTeam);
                if (leadingTeam == null) {
                    this.end(null);
                    return;
                }

                int leadingPoints = leadingTeam.getCompleteCount();

                for (BingoTeam team : this.getTeamManager().getActiveTeams()) {
                    if (team.getCompleteCount() == leadingPoints) {
                        tiedTeams.add(team);
                    } else {
                        team.outOfTheGame = true;
                    }
                }

                if (tiedTeams.size() == 1) {
                    this.bingo(leadingTeam);
                } else {
                    this.startDeathMatch(5);
                }
            } else if (event.getTimer() == this.startingTimer) {
                this.timer.start();
                this.gameStarted = true;
                BingoPlaySoundEvent soundEvent = new BingoPlaySoundEvent(this.session, Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST);
                BingoPlaySoundEvent soundEvent2 = new BingoPlaySoundEvent(this.session, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH);
                Bukkit.getPluginManager().callEvent(soundEvent);
                Bukkit.getPluginManager().callEvent(soundEvent2);
            }
        }
    }

    public void handlePlayerMove(PlayerMoveEvent event) {
        if (!this.gameStarted) {
            BingoParticipant participant = this.teamManager.getPlayerAsParticipant(event.getPlayer());
            if (participant != null) {
                Location newLoc = event.getTo();
                newLoc.setX(event.getFrom().getX());
                newLoc.setZ(event.getFrom().getZ());
                event.setTo(newLoc);
            }
        }
    }

    public void handlePlayerItemDamaged(PlayerItemDamageEvent event) {
        if (this.settings.effects().contains(EffectOptionFlags.NO_DURABILITY)) {
            Material itemType = event.getItem().getType();
            if (MaterialHelper.isTool(itemType) || MaterialHelper.isArmor(itemType)) {
                event.setCancelled(true);
            }
        }
    }

    @Override
    public void setup() {
        this.start();
    }

    @Override
    public void end() {
        this.end(null);
    }

    @Override
    public void handleSettingsUpdated(BingoSettingsUpdatedEvent event) {
    }

    @NotNull
    @Override
    public BingoSession getSession() {
        return this.session;
    }

    @Override
    public void handlePlayerJoinedSessionWorld(PlayerJoinedSessionWorldEvent event) {
        if (this.teamManager.getPlayerAsParticipant(event.getPlayer()) instanceof BingoPlayer player) {
            player.giveEffects(this.settings.effects(), this.config.getOptionValue(BingoOptions.GRACE_PERIOD));
        }
    }

    @Override
    public void handlePlayerLeftSessionWorld(PlayerLeftSessionWorldEvent event) {
        if (this.teamManager.getPlayerAsParticipant(event.getPlayer()) instanceof BingoPlayer player) {
            player.takeEffects(false);
        }
    }

    @Override
    public void handleParticipantJoinedTeam(ParticipantJoinedTeamEvent event) {
        if (event.getParticipant() instanceof BingoPlayer player) {
            player.giveEffects(this.settings.effects(), this.config.getOptionValue(BingoOptions.GRACE_PERIOD));
        }
    }

    @Override
    public void handleParticipantLeftTeam(ParticipantLeftTeamEvent event) {
        if (event.getParticipant() instanceof BingoPlayer player) {
            player.takeEffects(false);
        }
    }
}
