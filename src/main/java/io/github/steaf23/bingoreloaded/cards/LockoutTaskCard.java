package io.github.steaf23.bingoreloaded.cards;

import java.util.List;
import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.gui.inventory.card.CardMenu;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.player.team.BingoTeamContainer;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import org.jetbrains.annotations.NotNull;

public class LockoutTaskCard extends TaskCard {
    private final BingoSession session;
    private final BingoTeamContainer teams;

    public LockoutTaskCard(@NotNull CardMenu menu, CardSize size, BingoSession session, BingoTeamContainer teams) {
        super(menu, size);
        this.session = session;
        this.teams = teams;
        menu.setInfo(BingoMessage.INFO_LOCKOUT_NAME.asPhrase(), BingoMessage.INFO_LOCKOUT_DESC.asMultiline());
    }

    @Override
    public boolean hasTeamWon(BingoTeam team) {
        int open = (int)this.getTasks().stream().filter(t -> !t.isCompleted() && !t.isVoided()).count();
        int lead = this.teams.getLeadingTeam().getCompleteCount();

        // 剩下的全拿到也追不上的队伍都要淘汰
        for (BingoTeam other : List.copyOf(this.teams.getTeams())) {
            if (!other.outOfTheGame && open + other.getCompleteCount() < lead) {
                this.dropTeam(other, this.session);
            }
        }

        long teamsLeft = this.teams.getTeams().stream().filter(t -> !t.outOfTheGame).count();
        if (team.outOfTheGame || teamsLeft > 2) {
            return false;
        }

        long validTasks = this.getTasks().stream().filter(t -> !t.isVoided()).count();
        return teamsLeft < 2 || team.getCompleteCount() > validTasks / 2;
    }

    /** 每个任务都有了归属或已作废。 */
    public boolean isFinished() {
        return this.getTasks().stream().allMatch(t -> t.isCompleted() || t.isVoided());
    }

    public LockoutTaskCard copy() {
        return this;
    }

    @Override
    public boolean canGenerateSeparateCards() {
        return false;
    }

    public void dropTeam(BingoTeam team, BingoSession session) {
        if (!team.outOfTheGame) {
            BingoMessage.DROPPED.sendToAudience(session, team.getColoredName());
            team.outOfTheGame = true;

            for (GameTask task : this.getTasks()) {
                if (task.isCompletedBy(team)) {
                    task.setVoided(true);
                }
            }
        }
    }
}
