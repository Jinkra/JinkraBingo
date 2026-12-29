package io.github.steaf23.bingoreloaded.gui.hud;

import io.github.steaf23.bingoreloaded.data.ScoreboardData;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.player.team.SoloTeamManager;
import io.github.steaf23.bingoreloaded.player.team.TeamManager;
import io.github.steaf23.bingoreloaded.settings.BingoSettings;
import io.github.steaf23.bingoreloaded.slatt.SlattScoring;
import io.github.steaf23.playerdisplay.PlayerDisplay;
import io.github.steaf23.playerdisplay.scoreboard.HUDRegistry;
import io.github.steaf23.playerdisplay.scoreboard.PlayerHUD;
import io.github.steaf23.playerdisplay.scoreboard.PlayerHUDGroup;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;

public class BingoGameHUDGroup extends PlayerHUDGroup {
    private final Map<String, Integer> teamScores;
    private final BingoSession session;
    private final boolean showPlayerNames;
    private final ScoreboardData.SidebarTemplate template;
    private static final Component PLAYER_PREFIX = PlayerDisplay.MINI_BUILDER.deserialize("<gray><bold> ┗ </bold></gray><white>");

    public BingoGameHUDGroup(HUDRegistry registry, BingoSession session, boolean showPlayerNames) {
        super(registry);
        this.session = session;
        this.teamScores = new HashMap<>();
        this.showPlayerNames = showPlayerNames;
        this.template = new ScoreboardData().loadTemplate("game", this.registeredFields);
    }

    public void updateWinScore(BingoSettings settings) {
        String goal = "-";
        switch (settings.mode()) {
            case HOTSWAP:
                if (settings.useScoreAsWinCondition()) {
                    goal = Integer.toString(settings.hotswapGoal());
                }
                break;
            case COMPLETE:
                if (settings.useScoreAsWinCondition()) {
                    goal = Integer.toString(settings.completeGoal());
                }
                break;
            case REGULAR:
                SlattScoring scoring = this.session.getScoring();
                goal = scoring != null ? Integer.toString(scoring.getWinScore()) : "-----";
                break;
            case LOCKOUT:
                goal = Integer.toString(settings.size().fullCardSize);
        }

        this.addSidebarArgument("win_goal", new Component[]{Component.text(goal)});
        this.updateVisible();
    }

    public void updateTeamScores() {
        if (this.session.isRunning()) {
            SlattScoring scoring = this.session.getScoring();

            for (BingoTeam t : this.session.teamManager.getActiveTeams()) {
                this.teamScores.put(t.getIdentifier(), scoring != null ? scoring.getPoints(t) : t.getCompleteCount());
            }

            List<Component> teamInfo = new ArrayList<>();
            TeamManager teamManager = this.session.teamManager;
            int spaceLeft = 15 - this.template.lines().length;
            boolean condensedDisplay = !this.showPlayerNames
                || teamManager.getTeamCount() + teamManager.getParticipantCount() > spaceLeft
                || teamManager instanceof SoloTeamManager;
            teamManager.getActiveTeams()
                .getTeams()
                .stream()
                .sorted(Comparator.<BingoTeam>comparingInt(t -> this.teamScores.getOrDefault(t.getIdentifier(), 0)).reversed())
                .forEach(
                    team -> {
                        Component teamScore;
                        if (teamManager instanceof SoloTeamManager) {
                            teamScore = team.getColoredName();
                        } else {
                            teamScore = team.getPrefix();
                        }

                        teamScore = teamScore.append(
                            Component.text(": ", NamedTextColor.WHITE)
                                .append(Component.text(this.teamScores.getOrDefault(team.getIdentifier(), 0)).decorate(TextDecoration.BOLD))
                        );
                        teamInfo.add(teamScore);
                        if (!condensedDisplay) {
                            for (BingoParticipant player : team.getMembers()) {
                                teamInfo.add(PLAYER_PREFIX.append(player.getDisplayName()));
                            }
                        }
                    }
                );
            this.addSidebarArgument("team_info", teamInfo.toArray(Component[]::new));
            this.updateVisible();
        }
    }

    public void setup(BingoSettings settings) {
        this.teamScores.clear();
        this.updateTeamScores();
        this.updateWinScore(settings);
    }

    @Override
    protected PlayerHUD createHUDForPlayer(Player player) {
        return new TemplatedPlayerHUD(player, "Team Score", this.template);
    }
}
