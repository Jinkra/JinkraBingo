package io.github.steaf23.bingoreloaded.data;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.data.core.DataAccessor;
import io.github.steaf23.playerdisplay.PlayerDisplay;
import io.github.steaf23.playerdisplay.util.BlockColor;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.apache.commons.text.WordUtils;
import org.jetbrains.annotations.NotNull;

public class TeamData {
    private final DataAccessor data = BingoReloaded.getDataAccessor("data/teams");

    public Map<String, TeamData.TeamTemplate> getTeams() {
        Map<String, TeamData.TeamTemplate> teams = new HashMap<>();

        for (String key : this.data.getKeys()) {
            teams.put(key, this.data.getSerializable(key, TeamData.TeamTemplate.class));
        }

        return teams;
    }

    public void addTeam(@NotNull String key, String name, TextColor color) {
        if (key.isEmpty()) {
            key = this.getNewTeamId();
        }

        this.data.setSerializable(key, TeamData.TeamTemplate.class, new TeamData.TeamTemplate(name, color));
        this.data.saveChanges();
    }

    public void addTeam(@NotNull String key, TeamData.TeamTemplate template) {
        this.addTeam(key, template.stringName(), template.color());
    }

    public TeamData.TeamTemplate getTeam(String key, TeamData.TeamTemplate def) {
        return this.data.getSerializable(key, TeamData.TeamTemplate.class, def);
    }

    public void removeTeam(String key) {
        this.data.erase(key);
        this.data.saveChanges();
    }

    public void reset() {
        for (String team : this.getTeams().keySet()) {
            this.data.erase(team);
        }

        this.data.saveChanges();

        for (BlockColor col : BlockColor.values()) {
            this.addTeam(col.name, WordUtils.capitalize(col.name.replace("_", " ")), col.textColor);
        }
    }

    public String getNewTeamId() {
        int id = 0;
        List<String> keys = this.data.getKeys().stream().sorted().toList();

        while (keys.contains(String.valueOf(id))) {
            id++;
        }

        return String.valueOf(id);
    }

    public static record TeamTemplate(String stringName, TextColor color) {
        public Component nameComponent() {
            return PlayerDisplay.MINI_BUILDER.deserialize(this.stringName);
        }
    }
}
