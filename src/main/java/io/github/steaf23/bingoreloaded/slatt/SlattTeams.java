package io.github.steaf23.bingoreloaded.slatt;

import java.util.List;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

public final class SlattTeams {
    public static final int MIN_TEAMS = 2;
    public static final int MAX_TEAMS = 4;
    public static final int MAX_TEAM_SIZE = 4;
    public static final List<SlattTeams.Template> TEMPLATES = List.of(
        new SlattTeams.Template("red", "<red>红队", NamedTextColor.RED),
        new SlattTeams.Template("blue", "<blue>蓝队", NamedTextColor.BLUE),
        new SlattTeams.Template("yellow", "<yellow>黄队", NamedTextColor.YELLOW),
        new SlattTeams.Template("green", "<green>绿队", NamedTextColor.GREEN)
    );
    public static final List<String> TEAM_IDS = TEMPLATES.stream().map(SlattTeams.Template::id).toList();

    private SlattTeams() {
    }

    public static int indexOf(String teamId) {
        int idx = TEAM_IDS.indexOf(teamId);
        return idx < 0 ? 0 : idx;
    }

    public static record Template(String id, String displayName, TextColor color) {
    }
}
