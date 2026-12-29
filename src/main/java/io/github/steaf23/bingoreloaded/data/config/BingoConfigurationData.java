package io.github.steaf23.bingoreloaded.data.config;

import io.github.steaf23.bingoreloaded.data.core.configuration.ConfigDataAccessor;
import io.github.steaf23.bingoreloaded.data.core.tag.TagDataType;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class BingoConfigurationData {
    private final ConfigDataAccessor config;
    Map<ConfigurationOption<?>, Object> options;

    public BingoConfigurationData(ConfigDataAccessor config) {
        this.config = config;
        this.options = new HashMap<>();
        this.setOptionValue(BingoOptions.CONFIGURATION, BingoOptions.PluginConfiguration.valueOf(config.getString("configuration", "SINGULAR")));
        this.setOptionValue(BingoOptions.DEFAULT_WORLD_NAME, config.getString("defaultWorldName", "world"));
        this.setOptionValue(BingoOptions.LANGUAGE, "languages/" + config.getString("language", "en_us.yml"));
        this.setOptionValue(BingoOptions.SAVE_PLAYER_STATISTICS, config.getBoolean("savePlayerStatistics", false));
        this.setOptionValue(BingoOptions.SEND_COMMAND_AFTER_GAME_ENDS, config.getString("sendCommandAfterGameEnds", ""));
        this.setOptionValue(BingoOptions.VOTE_USING_COMMANDS_ONLY, config.getBoolean("voteUsingCommandsOnly", false));
        this.setOptionValue(BingoOptions.SELECT_TEAMS_USING_COMMANDS_ONLY, config.getBoolean("selectTeamsUsingCommandsOnly", false));
        this.setOptionValue(BingoOptions.DISABLE_SCOREBOARD_SIDEBAR, config.getBoolean("disableScoreboardSidebar", false));
        this.setOptionValue(BingoOptions.USE_INCLUDED_RESOURCE_PACK, false);
        this.setOptionValue(BingoOptions.ENABLE_DEBUG_LOGGING, config.getBoolean("enableDebugLogging", false));
        this.setOptionValue(BingoOptions.SINGLE_PLAYER_TEAMS, config.getBoolean("singlePlayerTeams", false));
        this.setOptionValue(BingoOptions.MINIMUM_PLAYER_COUNT, config.getInt("minimumPlayerCount", 4));
        this.setOptionValue(BingoOptions.PLAYER_WAIT_TIME, config.getInt("playerWaitTime", 30));
        this.setOptionValue(BingoOptions.GAME_RESTART_TIME, config.getInt("gameRestartTime", 20));
        this.setOptionValue(BingoOptions.USE_VOTE_SYSTEM, config.getBoolean("useVoteSystem", true));
        this.setOptionValue(BingoOptions.PREVENT_PLAYER_GRIEFING, config.getBoolean("preventPlayerGriefing", true));
        this.setOptionValue(BingoOptions.SLATT_WIN_SCORE, config.getInt("slattWinScore", 20));
        this.setOptionValue(BingoOptions.SLATT_RESET_WORLD_EACH_GAME, config.getBoolean("slattResetWorldEachGame", true));
        this.setOptionValue(BingoOptions.SLATT_AUTO_JOIN_SESSION, config.getBoolean("slattAutoJoinSession", true));
        this.setOptionValue(BingoOptions.SLATT_AUTO_START, config.getBoolean("slattAutoStart", false));
        this.setOptionValue(BingoOptions.SLATT_LOBBY_WORLD, config.getString("slattLobbyWorld", "world"));
        this.setOptionValue(BingoOptions.SLATT_PREVENT_FRIENDLY_FIRE, config.getBoolean("slattPreventFriendlyFire", true));
        this.setOptionValue(
            BingoOptions.VOTE_LIST,
            new BingoConfigurationData.VoteList(
                config.getList("voteList.gamemodes", TagDataType.STRING),
                config.getList("voteList.kits", TagDataType.STRING),
                config.getList("voteList.cards", TagDataType.STRING),
                config.getList("voteList.cardsizes", TagDataType.STRING)
            )
        );
        this.setOptionValue(BingoOptions.STARTING_COUNTDOWN_TIME, config.getInt("startingCountdownTime", 10));
        this.setOptionValue(BingoOptions.TELEPORT_MAX_DISTANCE, config.getInt("teleportMaxDistance", 1000000));
        this.setOptionValue(
            BingoOptions.PLAYER_TELEPORT_STRATEGY, BingoOptions.PlayerTeleportStrategy.valueOf(config.getString("playerTeleportStrategy", "ALL"))
        );
        this.setOptionValue(BingoOptions.TELEPORT_AFTER_DEATH, config.getBoolean("teleportBackAfterDeathMessage", true));
        this.setOptionValue(BingoOptions.TELEPORT_AFTER_DEATH_PERIOD, config.getInt("teleportAfterDeathPeriod", 60));
        this.setOptionValue(BingoOptions.GO_UP_WAND_UP_DISTANCE, config.getInt("GoUpWand.upDistance", 75));
        this.setOptionValue(BingoOptions.GO_UP_WAND_DOWN_DISTANCE, config.getInt("GoUpWand.downDistance", 5));
        this.setOptionValue(BingoOptions.GO_UP_WAND_COOLDOWN, config.getDouble("GoUpWand.cooldown", 5.0));
        this.setOptionValue(BingoOptions.GO_UP_WAND_PLATFORM_LIFETIME, config.getInt("GoUPWand.platformLifetime", 10));
        this.setOptionValue(BingoOptions.GRACE_PERIOD, config.getInt("gracePeriod", 30));
        this.setOptionValue(BingoOptions.REMOVE_TASK_ITEMS, config.getBoolean("removeTaskItems", true));
        this.setOptionValue(BingoOptions.ENABLE_TEAM_CHAT, config.getBoolean("enableTeamChat", true));
        this.setOptionValue(BingoOptions.KEEP_SCOREBOARD_VISIBLE, config.getBoolean("keepScoreboardVisible", true));
        this.setOptionValue(BingoOptions.SHOW_PLAYER_IN_SCOREBOARD, config.getBoolean("showPlayerInScoreboard", true));
        this.setOptionValue(BingoOptions.DISABLE_ADVANCEMENTS, config.getBoolean("disableAdvancements", false));
        this.setOptionValue(BingoOptions.DISABLE_STATISTICS, config.getBoolean("disableStatistics", false));
        this.setOptionValue(BingoOptions.END_GAME_WITHOUT_TEAMS, config.getBoolean("endGameWithoutTeams", true));
        this.setOptionValue(BingoOptions.USE_MAP_RENDERER, config.getBoolean("useMapRenderer", true));
        this.setOptionValue(BingoOptions.SHOW_ADVANCEMENT_ITEMS, config.getBoolean("showAdvancementItems", true));
        this.setOptionValue(BingoOptions.ALLOW_VIEWING_ALL_CARDS, config.getBoolean("allowViewingAllCards", true));
        this.setOptionValue(
            BingoOptions.HOTSWAP_CONFIG,
            new BingoConfigurationData.HotswapConfig(
                config.getInt("hotswapMode.minimumExpirationTime", 3),
                config.getInt("hotswapMode.maximumExpirationTime", 20),
                config.getInt("hotswapMode.recoverTime", 10),
                config.getBoolean("hotswapMode.showExpirationAsDurability", true)
            )
        );
        this.setOptionValue(BingoOptions.SAVE_PLAYER_INFORMATION, config.getBoolean("savePlayerInformation", true));
        this.setOptionValue(
            BingoOptions.LOAD_PLAYER_INFORMATION_STRATEGY,
            BingoOptions.LoadPlayerInformationStrategy.valueOf(config.getString("loadPlayerInformationStrategy", "AFTER_LEAVING_WORLD"))
        );
        this.setOptionValue(BingoOptions.DEFAULT_WORLDS, new ConfigurationOption.StringList(config.getList("defaultWorlds", TagDataType.STRING)));
        this.setOptionValue(BingoOptions.RESET_DEFAULT_WORLDS, config.getBoolean("clearDefaultWorlds", true));
    }

    public <DataType> DataType getOptionValue(@Nullable ConfigurationOption<DataType> option) {
        if (!this.options.containsKey(option)) {
            if (option != null) {
                ConsoleMessenger.bug("Cannot read config option " + option.getConfigName(), this);
            } else {
                ConsoleMessenger.bug("Config option does not exist, throwing error!", this);
            }

            return null;
        } else {
            return (DataType)this.options.get(option);
        }
    }

    public <DataType> void setOptionValue(@NotNull ConfigurationOption<DataType> option, DataType value) {
        this.options.put(option, value);
    }

    public <DataType> boolean setOptionValueFromString(@NotNull ConfigurationOption<DataType> option, String value) {
        Optional<DataType> someValue = option.fromString(value);
        if (someValue.isPresent()) {
            DataType val = someValue.get();
            this.options.put(option, val);
            option.toDataStorage(this.config, val);
            this.config.saveChanges();
            return true;
        } else {
            return false;
        }
    }

    @NotNull
    public Optional<ConfigurationOption<?>> getOptionFromName(String name) {
        for (ConfigurationOption<?> o : this.options.keySet()) {
            if (o.getConfigName().equals(name)) {
                return Optional.of(o);
            }
        }

        return Optional.empty();
    }

    public Set<ConfigurationOption<?>> getAvailableOptions() {
        return this.options.keySet();
    }

    public static record HotswapConfig(int minimumExpiration, int maximumExpiration, int recoveryTime, boolean showExpirationAsDurability) {
    }

    public static record VoteList(List<String> gamemodes, List<String> kits, List<String> cards, List<String> cardSizes) {
        public boolean isEmpty() {
            return this.gamemodes.isEmpty() && this.kits.isEmpty() && this.cards.isEmpty() && this.cardSizes.isEmpty();
        }
    }
}
