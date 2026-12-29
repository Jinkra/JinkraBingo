package io.github.steaf23.bingoreloaded.placeholder;

import java.util.Arrays;
import org.jetbrains.annotations.Nullable;

public enum BingoReloadedPlaceholder {
    CREATED_SESSION("created_session_"),
    COUNT_SESSION_PLAYERS("count_session_players_"),
    TEAM_FULL("team_full"),
    TEAM_COLOR("team_color"),
    TEAM_NAME("team_name"),
    CURRENT_TASKS_TEAM("current_tasks_team"),
    CURRENT_TASKS_PLAYER("current_tasks_player"),
    CURRENT_TIME("current_time"),
    GAME_STATUS("game_status"),
    SETTING_GAMEMODE("setting_gamemode"),
    SETTING_CARDSIZE("setting_cardsize"),
    SETTING_KIT("setting_kit"),
    SETTING_DURATION("setting_duration"),
    SETTING_EFFECTS("setting_effects"),
    SETTING_HOTSWAP_WINSCORE("setting_hotswap_winscore"),
    SETTING_HOTSWAP_EXPIRE("setting_hotswap_expire"),
    SETTING_COMPLETE_WINSCORE("setting_complete_winscore"),
    SETTING_SEED("setting_seed"),
    SETTING_TEAMSIZE("setting_teamsize"),
    SESSION_NAME("session_name"),
    GAMES_WINS("games_won"),
    GAMES_LOSSES("games_lost"),
    GAMES_PLAYED("games_played"),
    TASKS_COMPLETED("tasks_completed"),
    TASK_COMPLETED_RECORD("tasks_completed_record"),
    ITEM_USES_WAND("item_uses_wand");

    private final String placeholderName;

    private BingoReloadedPlaceholder(String placeholderName) {
        this.placeholderName = placeholderName;
    }

    @Nullable
    public static BingoReloadedPlaceholder fromString(String name) {
        return name.startsWith("created_session_")
            ? CREATED_SESSION
            : Arrays.stream(values()).filter(p -> p.placeholderName.equals(name)).findFirst().orElse(null);
    }

    public String getName() {
        return this.placeholderName;
    }
}
