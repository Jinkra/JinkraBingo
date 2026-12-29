package io.github.steaf23.bingoreloaded.gui.hud;

import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.player.team.TeamManager;
import io.github.steaf23.playerdisplay.scoreboard.TeamPacketHelper;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class TeamDisplay {
    private final BingoSession session;
    private final TeamManager manager;
    private final Map<UUID, Set<TeamDisplay.TeamInfo>> createdTeams;

    public TeamDisplay(BingoSession session) {
        this.session = session;
        this.manager = session.teamManager;
        this.createdTeams = new HashMap<>();
    }

    public void update() {
        this.reset();
        Set<BingoTeam> activeTeams = this.manager.getActiveTeams().getTeams();

        for (Player player : this.session.getPlayersInWorld()) {
            this.addTeamsForPlayer(player, activeTeams);
        }
    }

    public void addTeamsForPlayer(Player player, Set<BingoTeam> activeTeams) {
        for (TeamDisplay.TeamInfo t : this.createdTeams.getOrDefault(player.getUniqueId(), Set.of())) {
            boolean removeTeam = activeTeams.stream().noneMatch(bTeam -> bTeam.getIdentifier().equals(t.identifier()));
            if (removeTeam) {
                this.removeTeamForPlayer(t.identifier(), player);
            }
        }

        Set<TeamDisplay.TeamInfo> newTeams = activeTeams.stream().map(this::teamInfoFromBingoTeam).collect(Collectors.toSet());
        this.createdTeams.put(player.getUniqueId(), newTeams);

        for (TeamDisplay.TeamInfo team : newTeams) {
            this.createTeamForPlayer(team, player);
        }
    }

    private TeamDisplay.TeamInfo teamInfoFromBingoTeam(BingoTeam team) {
        return new TeamDisplay.TeamInfo(team.getIdentifier(), team.getName(), team.getPrefix(), null, team.getMemberNames());
    }

    private void createTeamForPlayer(TeamDisplay.TeamInfo team, Player player) {
        TeamPacketHelper.createTeamVisibleToPlayer(player, team.identifier(), team.displayName(), team.prefix(), team.suffix(), team.entries());
    }

    public void removeTeamForPlayer(String teamIdentifier, Player player) {
        TeamPacketHelper.removeTeamVisibleToPlayer(player, teamIdentifier);
    }

    public void clearTeamsForPlayer(@NotNull Player player) {
        for (TeamDisplay.TeamInfo info : this.createdTeams.getOrDefault(player.getUniqueId(), Set.of())) {
            this.removeTeamForPlayer(info.identifier(), player);
        }

        this.createdTeams.remove(player.getUniqueId());
    }

    public void reset() {
        for (Player player : this.session.getPlayersInWorld()) {
            this.clearTeamsForPlayer(player);
        }

        this.createdTeams.clear();
    }

    private static record TeamInfo(String identifier, Component displayName, @Nullable Component prefix, @Nullable Component suffix, Collection<String> entries) {
    }
}
