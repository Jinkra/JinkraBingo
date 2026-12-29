package io.github.steaf23.bingoreloaded.placeholder;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.data.BingoStatData;
import io.github.steaf23.bingoreloaded.data.BingoStatType;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.gameloop.GameManager;
import io.github.steaf23.bingoreloaded.gameloop.phase.BingoGame;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.settings.BingoSettings;
import io.github.steaf23.bingoreloaded.util.timer.GameTimer;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class BingoReloadedPlaceholderExpansion extends PlaceholderExpansion {
    private final BingoReloaded plugin;
    private final BingoPlaceholderFormatter formatter;

    public BingoReloadedPlaceholderExpansion(BingoReloaded plugin) {
        this.plugin = plugin;
        this.formatter = new BingoPlaceholderFormatter();
    }

    @NotNull
    @Override
    public String getIdentifier() {
        return "bingoreloaded";
    }

    @NotNull
    @Override
    public String getAuthor() {
        return String.join(", ", this.plugin.getPluginMeta().getAuthors());
    }

    @NotNull
    @Override
    public String getVersion() {
        return this.plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Nullable
    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        BingoReloadedPlaceholder placeholder = BingoReloadedPlaceholder.fromString(params);
        if (placeholder == null) {
            ConsoleMessenger.error("unexpected placeholder '" + params + "' not found in bingo reloaded.");
            return null;
        } else {
            Component defaultComponent = Component.text("-");

            Component placeholderComponent = (Component)(switch (placeholder) {
                case CREATED_SESSION -> {
                    String sessionName = params.replace(BingoReloadedPlaceholder.CREATED_SESSION.getName(), "");
                    BingoSession session = this.plugin.getGameManager().getSession(sessionName);
                    yield session == null ? Component.empty() : Component.text(sessionName);
                }
                case COUNT_SESSION_PLAYERS -> {
                    String sessionName = params.replace(BingoReloadedPlaceholder.COUNT_SESSION_PLAYERS.getName(), "");
                    BingoSession session = this.plugin.getGameManager().getSession(sessionName);
                    yield session == null ? Component.empty() : Component.text(session.teamManager.getParticipants().size());
                }
                case TEAM_FULL -> this.getPlayerTeamPlaceholder(player, true, true);
                case TEAM_COLOR -> this.getPlayerTeamPlaceholder(player, false, true);
                case TEAM_NAME -> this.getPlayerTeamPlaceholder(player, true, false);
                case CURRENT_TASKS_TEAM -> {
                    BingoTeam team = this.getPlayerTeam(player);
                    yield team == null ? defaultComponent : Component.text(team.getCompleteCount());
                }
                case CURRENT_TASKS_PLAYER -> {
                    BingoParticipant participant = this.getParticipant(player);
                    yield participant == null ? defaultComponent : Component.text(participant.getAmountOfTaskCompleted());
                }
                case CURRENT_TIME -> {
                    BingoSession session = this.getSession(player);
                    yield session == null
                        ? defaultComponent
                        : (session.phase() instanceof BingoGame game ? GameTimer.getTimeAsComponent(game.getGameTime()) : defaultComponent);
                }
                case GAME_STATUS -> {
                    ConsoleMessenger.error("placeholder bingoreloaded_game_status is not implemented yet!");
                    yield defaultComponent;
                }
                case SETTING_GAMEMODE -> {
                    BingoSettings settings = this.getSettings(player);
                    yield settings == null ? defaultComponent : settings.mode().asComponent();
                }
                case SETTING_CARDSIZE -> {
                    BingoSettings settings = this.getSettings(player);
                    yield settings == null ? defaultComponent : settings.size().asComponent();
                }
                case SETTING_KIT -> {
                    BingoSettings settings = this.getSettings(player);
                    yield settings == null ? defaultComponent : settings.kit().getDisplayName();
                }
                case SETTING_DURATION -> {
                    BingoSettings settings = this.getSettings(player);
                    yield settings == null ? defaultComponent : (settings.useCountdown() ? Component.text(settings.countdownDuration()) : defaultComponent);
                }
                case SETTING_EFFECTS -> {
                    ConsoleMessenger.error("placeholder bingoreloaded_setting_effect is not implemented yet!");
                    yield defaultComponent;
                }
                case SETTING_HOTSWAP_WINSCORE -> {
                    BingoSettings settings = this.getSettings(player);
                    yield settings == null ? defaultComponent : (settings.useScoreAsWinCondition() ? Component.text(settings.hotswapGoal()) : defaultComponent);
                }
                case SETTING_HOTSWAP_EXPIRE -> {
                    BingoSettings settings = this.getSettings(player);
                    yield settings == null ? defaultComponent : Component.text(settings.expireHotswapTasks());
                }
                case SETTING_COMPLETE_WINSCORE -> {
                    BingoSettings settings = this.getSettings(player);
                    yield settings == null
                        ? defaultComponent
                        : (settings.useScoreAsWinCondition() ? Component.text(settings.completeGoal()) : defaultComponent);
                }
                case SETTING_SEED -> {
                    BingoSettings settings = this.getSettings(player);
                    yield settings == null ? defaultComponent : Component.text(settings.seed());
                }
                case SETTING_TEAMSIZE -> {
                    BingoSettings settings = this.getSettings(player);
                    yield settings == null ? defaultComponent : Component.text(settings.maxTeamSize());
                }
                case SESSION_NAME -> this.getPlayerSessionPlaceholder(player);
                case GAMES_WINS -> this.getPlayerStatPlaceholder(player, BingoStatType.WINS);
                case GAMES_LOSSES -> this.getPlayerStatPlaceholder(player, BingoStatType.LOSSES);
                case GAMES_PLAYED -> this.getPlayerStatPlaceholder(player, BingoStatType.PLAYED);
                case TASKS_COMPLETED -> this.getPlayerStatPlaceholder(player, BingoStatType.TASKS);
                case TASK_COMPLETED_RECORD -> this.getPlayerStatPlaceholder(player, BingoStatType.RECORD_TASKS);
                case ITEM_USES_WAND -> this.getPlayerStatPlaceholder(player, BingoStatType.WAND_USES);
            });
            return placeholder == BingoReloadedPlaceholder.TEAM_FULL
                ? LegacyComponentSerializer.legacySection().serialize(placeholderComponent) + "§r"
                : LegacyComponentSerializer.legacySection().serialize(BingoMessage.createPhrase(this.getPlaceholderFormat(placeholder), placeholderComponent))
                    + "§r";
        }
    }

    private Component getPlayerTeamPlaceholder(OfflinePlayer player, boolean getName, boolean getColor) {
        GameManager gameManager = this.plugin.getGameManager();
        Component noTeamPlaceholder = Component.empty();
        Player onlinePlayer = Bukkit.getPlayer(player.getUniqueId());
        if (onlinePlayer != null) {
            BingoSession session = gameManager.getSessionFromWorld(onlinePlayer.getWorld());
            if (session == null) {
                return noTeamPlaceholder;
            } else {
                BingoParticipant participant = session.teamManager.getPlayerAsParticipant(onlinePlayer);
                return participant != null && participant.getTeam() != null
                    ? this.placeholderFromTeam(participant.getTeam(), getName, getColor)
                    : noTeamPlaceholder;
            }
        } else {
            for (String sessionName : gameManager.getSessionNames()) {
                BingoSession session = gameManager.getSession(sessionName);
                if (session == null) {
                    return noTeamPlaceholder;
                }

                for (BingoParticipant participant : session.teamManager.getParticipants()) {
                    if (participant.getId().equals(player.getUniqueId()) && participant.getTeam() != null) {
                        return this.placeholderFromTeam(participant.getTeam(), getName, getColor);
                    }
                }
            }

            return noTeamPlaceholder;
        }
    }

    private Component getPlayerStatPlaceholder(OfflinePlayer player, BingoStatType statType) {
        BingoStatData statData = new BingoStatData();
        return Component.text(statData.getPlayerStat(player.getUniqueId(), statType));
    }

    private Component placeholderFromTeam(@NotNull BingoTeam team, boolean getName, boolean getColor) {
        if (getColor && getName) {
            return BingoMessage.createPhrase(
                this.getPlaceholderFormat(BingoReloadedPlaceholder.TEAM_FULL).replace("{0}", "<" + team.getColor().toString() + ">").replace("{1}", "<0>"),
                this.placeholderFromTeam(team, true, false)
            );
        } else if (getColor) {
            return Component.empty();
        } else {
            return (Component)(getName
                ? BingoMessage.createPhrase(this.getPlaceholderFormat(BingoReloadedPlaceholder.TEAM_NAME), team.getName())
                : Component.empty());
        }
    }

    private Component getPlayerSessionPlaceholder(OfflinePlayer player) {
        BingoSession session = this.getSession(player);
        Component noSessionPlaceholder = Component.empty();
        return session == null
            ? noSessionPlaceholder
            : BingoMessage.createPhrase(
                this.getPlaceholderFormat(BingoReloadedPlaceholder.SESSION_NAME), Component.text(this.plugin.getGameManager().getNameOfSession(session))
            );
    }

    private String getPlaceholderFormat(BingoReloadedPlaceholder placeholder) {
        return this.formatter.format(placeholder);
    }

    @Nullable
    private BingoSession getSession(OfflinePlayer player) {
        GameManager gameManager = this.plugin.getGameManager();
        Player onlinePlayer = Bukkit.getPlayer(player.getUniqueId());
        if (onlinePlayer != null) {
            return gameManager.getSessionFromWorld(onlinePlayer.getWorld());
        } else {
            for (String sessionName : gameManager.getSessionNames()) {
                BingoSession session = gameManager.getSession(sessionName);

                for (BingoParticipant participant : session.teamManager.getParticipants()) {
                    if (participant.getId().equals(player.getUniqueId()) && participant.getTeam() != null) {
                        return session;
                    }
                }
            }

            return null;
        }
    }

    @Nullable
    private BingoParticipant getParticipant(OfflinePlayer player) {
        GameManager gameManager = this.plugin.getGameManager();
        Player onlinePlayer = Bukkit.getPlayer(player.getUniqueId());
        if (onlinePlayer != null) {
            BingoSession session = gameManager.getSessionFromWorld(onlinePlayer.getWorld());
            return session == null ? null : session.teamManager.getPlayerAsParticipant(onlinePlayer);
        } else {
            for (String sessionName : gameManager.getSessionNames()) {
                BingoSession session = gameManager.getSession(sessionName);

                for (BingoParticipant participant : session.teamManager.getParticipants()) {
                    if (participant.getId().equals(player.getUniqueId()) && participant.getTeam() != null) {
                        return participant;
                    }
                }
            }

            return null;
        }
    }

    @Nullable
    private BingoTeam getPlayerTeam(OfflinePlayer player) {
        BingoParticipant participant = this.getParticipant(player);
        return participant == null ? null : participant.getTeam();
    }

    @Nullable
    private BingoSettings getSettings(OfflinePlayer player) {
        BingoSession session = this.getSession(player);
        return session == null ? null : session.settingsBuilder.view();
    }
}
