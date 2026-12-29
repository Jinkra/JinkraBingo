package io.github.steaf23.bingoreloaded.gameloop;

import io.github.steaf23.bingoreloaded.settings.BingoSettings;
import org.bukkit.Location;
import io.github.steaf23.bingoreloaded.slatt.SlattLobby;
import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.data.PlayerSerializationData;
import io.github.steaf23.bingoreloaded.data.config.BingoConfigurationData;
import io.github.steaf23.bingoreloaded.data.config.BingoOptions;
import io.github.steaf23.bingoreloaded.data.core.helper.SerializablePlayer;
import io.github.steaf23.bingoreloaded.data.world.WorldData;
import io.github.steaf23.bingoreloaded.data.world.WorldGroup;
import io.github.steaf23.bingoreloaded.event.PrepareNextBingoGameEvent;
import io.github.steaf23.bingoreloaded.event.core.BingoEventListener;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.BingoPlayer;
import io.github.steaf23.bingoreloaded.slatt.SlattBroadcasterConsole;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.scoreboard.HUDRegistry;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class GameManager {
    protected final Map<String, BingoSession> sessions;
    private final JavaPlugin plugin;
    private final BingoConfigurationData config;
    private final MenuBoard menuBoard;
    private final HUDRegistry hudRegistry;
    private final PlayerSerializationData playerData;
    private final BingoEventListener eventListener;
    private final WorldData worldData;
    private boolean teleportingPlayer;

    public GameManager(@NotNull JavaPlugin plugin, BingoConfigurationData config, MenuBoard menuBoard, HUDRegistry hudRegistry) {
        this.plugin = plugin;
        this.config = config;
        this.menuBoard = menuBoard;
        this.hudRegistry = hudRegistry;
        this.worldData = new WorldData(plugin);
        this.sessions = new HashMap<>();
        this.playerData = new PlayerSerializationData();
        this.eventListener = new BingoEventListener(
            this, config.getOptionValue(BingoOptions.DISABLE_ADVANCEMENTS), config.getOptionValue(BingoOptions.DISABLE_STATISTICS)
        );
        this.teleportingPlayer = false;
        Bukkit.getPluginManager().registerEvents(this.eventListener, plugin);
        Boolean clearDefaultWorlds = config.getOptionValue(BingoOptions.RESET_DEFAULT_WORLDS);
        if (clearDefaultWorlds == null || clearDefaultWorlds) {
            this.worldData.clearWorlds();
        }
    }

    public void setup(List<String> worldNames) {
        for (String world : worldNames) {
            this.createSession(world);
        }

        ConsoleMessenger.log("Created world(s) " + worldNames);
    }

    public boolean createSession(String sessionName) {
        if (this.sessions.containsKey(sessionName)) {
            ConsoleMessenger.error("An instance of Bingo already exists in world '" + sessionName + "'!");
            return false;
        } else {
            BingoSession session = new BingoSession(this.menuBoard, this.hudRegistry, this.worldData.createWorldGroup(sessionName), this.config);
            this.sessions.put(sessionName, session);
            return true;
        }
    }

    public boolean destroySession(String sessionName) {
        if (!this.sessions.containsKey(sessionName)) {
            return false;
        } else {
            this.endGame(sessionName);
            WorldGroup group = this.worldData.getWorldGroup(sessionName);
            if (group == null) {
                ConsoleMessenger.bug("Could not destroy worlds from session properly", this);
                return false;
            } else {
                this.worldData.destroyWorldGroup(group);
                this.sessions.get(sessionName).destroy();
                this.sessions.remove(sessionName);
                return true;
            }
        }
    }

    public boolean startGame(String sessionName) {
        if (!this.sessions.containsKey(sessionName)) {
            ConsoleMessenger.log("Cannot start a game that doesn't exist, create it first using '/autobingo <world> create'!");
            return false;
        } else if (this.isSessionRunning(sessionName)) {
            ConsoleMessenger.log("Could not start bingo because the game is already running on world '" + sessionName + "'!");
            return false;
        } else {
            this.sessions.get(sessionName).startGame();
            return true;
        }
    }

    public boolean endGame(String sessionName) {
        if (!this.isSessionRunning(sessionName)) {
            ConsoleMessenger.log("Could not end bingo because no game was started on world '" + sessionName + "'!");
            return false;
        } else {
            BingoSession session = this.sessions.get(sessionName);
            session.endGame();
            return true;
        }
    }

    public boolean resetSessionWorld(String sessionName) {
        if (!this.sessions.containsKey(sessionName)) {
            ConsoleMessenger.error("SLATT: 无法重置不存在的会话 '" + sessionName + "'");
            return false;
        } else {
            List<Player> playersToBringBack = new ArrayList<>();
            World fallback = Bukkit.getWorlds().get(0);
            Location lobby = SlattLobby.location(this.config);
            // 等待区属于新会话，留在那里就行，由新会话统一初始化
            boolean bringBack = lobby == null && !this.sessions.get(sessionName).ownsWorld(fallback);
            WorldGroup group = this.worldData.getWorldGroup(sessionName);
            if (group != null) {
                for (Player p : group.getPlayers()) {
                    if (bringBack) {
                        playersToBringBack.add(p);
                    }

                    SlattLobby.send(p, lobby != null ? lobby : fallback.getSpawnLocation());
                }
            }

            // 新会话会读默认预设，这里把面板上改过的设置带过去
            BingoSettings settings = this.sessions.get(sessionName).settingsBuilder.view();
            this.sessions.get(sessionName).destroy();
            this.sessions.remove(sessionName);
            if (group != null && !this.worldData.destroyWorldGroup(group)) {
                ConsoleMessenger.error("SLATT: 世界组 '" + sessionName + "' 未能完全删除，将尝试继续重建。");
            }

            BingoSession fresh = new BingoSession(this.menuBoard, this.hudRegistry, this.worldData.createWorldGroup(sessionName), this.config);
            this.sessions.put(sessionName, fresh);
            fresh.settingsBuilder.fromOther(settings);
            ConsoleMessenger.log(Component.text("SLATT: 已重置地图 '" + sessionName + "'").color(NamedTextColor.LIGHT_PURPLE));
            if (!playersToBringBack.isEmpty()) {
                BingoReloaded.scheduleTask(t -> {
                    for (Player px : playersToBringBack) {
                        if (px.isOnline()) {
                            this.teleportPlayerToSession(px, sessionName);
                        }
                    }
                }, 1L);
            }

            return true;
        }
    }

    public MenuBoard getMenuBoard() {
        return this.menuBoard;
    }

    public BingoSession getSession(String sessionName) {
        return this.sessions.containsKey(sessionName) ? this.sessions.get(sessionName) : null;
    }

    @Nullable
    public BingoSession getSessionFromWorld(@NotNull World world) {
        for (String session : this.sessions.keySet()) {
            BingoSession s = this.sessions.get(session);
            if (s.ownsWorld(world)) {
                return s;
            }
        }

        return null;
    }

    public String getNameOfSession(@Nullable BingoSession session) {
        return session == null ? "" : this.getSessionNames().stream().filter(name -> this.getSession(name) == session).findFirst().orElse("");
    }

    public void onPluginDisable() {
        HandlerList.unregisterAll(this.eventListener);

        for (String session : this.sessions.keySet()) {
            this.sessions.get(session).destroy();
        }
    }

    public BingoConfigurationData getGameConfig() {
        return this.config;
    }

    public boolean isSessionRunning(String sessionName) {
        return this.sessions.containsKey(sessionName) && this.sessions.get(sessionName).isRunning();
    }

    public boolean canPlayerOpenMenus(Player player) {
        return this.getSessionFromWorld(player.getWorld()) != null;
    }

    public boolean teleportPlayerToSession(Player player, String sessionName) {
        WorldGroup bingoWorld = this.worldData.getWorldGroup(sessionName);
        if (bingoWorld == null) {
            return false;
        } else {
            bingoWorld.teleportPlayer(player);
            return true;
        }
    }

    @Nullable
    public BingoSession getSessionOfPlayer(Player player) {
        for (String sessionName : this.sessions.keySet()) {
            BingoSession session = this.sessions.get(sessionName);
            BingoParticipant participant = session.teamManager.getPlayerAsParticipant(player);
            if (participant != null) {
                return session;
            }
        }

        return null;
    }

    public Collection<String> getSessionNames() {
        return this.sessions.keySet();
    }

    public void handlePlayerTeleport(PlayerTeleportEvent event) {
        World sourceWorld = event.getFrom().getWorld();
        World targetWorld = event.getTo().getWorld();
        if (sourceWorld != targetWorld) {
            if (this.teleportingPlayer) {
                this.teleportingPlayer = false;
            } else if (sourceWorld == null) {
                ConsoleMessenger.bug("Source world is invalid", this);
            } else if (targetWorld == null) {
                ConsoleMessenger.bug("Target world is invalid", this);
            } else {
                BingoSession sourceSession = this.getSessionFromWorld(sourceWorld);
                BingoSession targetSession = this.getSessionFromWorld(targetWorld);
                if (sourceSession != targetSession) {
                    boolean savePlayerInformation = this.config.getOptionValue(BingoOptions.SAVE_PLAYER_INFORMATION);
                    if (sourceSession != null) {
                        if (targetSession == null) {
                            event.getPlayer().getInventory().clear();
                            if (savePlayerInformation) {
                                this.teleportingPlayer = true;
                                BingoReloaded.scheduleTask(t -> {
                                    if (this.playerData.loadPlayer(event.getPlayer()) == null) {
                                    }
                                });
                                event.setCancelled(true);
                            }
                        }

                        sourceSession.removePlayer(event.getPlayer());
                    }

                    if (targetSession != null) {
                        if (savePlayerInformation && sourceSession == null) {
                            SerializablePlayer serializablePlayer = SerializablePlayer.fromPlayer(this.plugin, event.getPlayer());
                            serializablePlayer.location = event.getFrom();
                            this.playerData.savePlayer(serializablePlayer, false);
                        }

                        BingoSession previousSession = this.getSessionOfPlayer(event.getPlayer());
                        if (previousSession != null) {
                            BingoParticipant participant = previousSession.teamManager.getPlayerAsParticipant(event.getPlayer());
                            if (participant != null) {
                                previousSession.removeParticipant(participant);
                            } else {
                                BingoPlayer playerProxy = new BingoPlayer(event.getPlayer(), previousSession);
                                previousSession.removeParticipant(playerProxy);
                            }
                        }

                        event.getPlayer().setRespawnLocation(targetSession.getOverworld().getSpawnLocation(), true);
                        targetSession.addPlayer(event.getPlayer());
                    }
                }
            }
        }
    }

    public void handlePlayerJoinsServer(PlayerJoinEvent event) {
        BingoReloaded.scheduleTask(t -> {
            if (event.getPlayer().isOnline()) {
                SlattBroadcasterConsole.refreshFor(event.getPlayer());
            }
        }, 1L);
        BingoSession targetSession = this.getSessionFromWorld(event.getPlayer().getWorld());
        if (targetSession != null) {
            targetSession.addPlayer(event.getPlayer());
        }
    }

    public void handlePlayerQuitsServer(PlayerQuitEvent event) {
        BingoSession sourceSession = this.getSessionFromWorld(event.getPlayer().getWorld());
        if (sourceSession != null) {
            sourceSession.removePlayer(event.getPlayer());
        }
    }

    public void handlePrepareNextBingoGame(PrepareNextBingoGameEvent event) {
        if (this.config.getOptionValue(BingoOptions.SAVE_PLAYER_INFORMATION)
            && this.config.getOptionValue(BingoOptions.LOAD_PLAYER_INFORMATION_STRATEGY) == BingoOptions.LoadPlayerInformationStrategy.AFTER_GAME) {
            for (BingoParticipant participant : event.getSession().teamManager.getParticipants()) {
                participant.sessionPlayer().ifPresent(player -> {
                    event.getSession().teamManager.removeMemberFromTeam(participant);
                    this.playerData.loadPlayer(player);
                });
            }
        }
    }

    public PlayerSerializationData getPlayerData() {
        return this.playerData;
    }
}
