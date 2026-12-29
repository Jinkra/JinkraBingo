package io.github.steaf23.bingoreloaded.tasks.tracker;

import io.github.steaf23.bingoreloaded.gameloop.phase.BingoGame;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.BingoPlayer;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.tasks.BingoStatistic;
import io.github.steaf23.bingoreloaded.tasks.data.StatisticTask;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerStatisticIncrementEvent;

public class StatisticTracker {
    private final List<StatisticProgress> statistics = new ArrayList<>();

    public double getProgressLeft(BingoPlayer player, BingoStatistic statistic) {
        List<StatisticProgress> statProgress = this.statistics
            .stream()
            .filter(progress -> progress.getParticipant().equals(player) && progress.getStatistic().equals(statistic))
            .toList();
        return statProgress.size() != 1 ? Double.MAX_VALUE : (double)statProgress.getFirst().getProgressLeft();
    }

    public void addStatistic(StatisticTask statTask, BingoParticipant participant) {
        if (!this.statistics
            .stream()
            .anyMatch(progress -> progress.getParticipant().equals(participant) && progress.getStatistic().equals(statTask.statistic()))) {
            this.setPlayerStatistic(statTask.statistic(), participant, 0);
            this.statistics.add(new StatisticProgress(statTask.statistic(), participant, statTask.count()));
        }
    }

    public void removeStatistic(StatisticTask task) {
        this.statistics.removeIf(progress -> progress.getStatistic().equals(task.statistic()));
    }

    public void updateProgress() {
        this.statistics.forEach(StatisticProgress::updatePeriodicProgress);
        this.statistics.removeIf(StatisticProgress::done);
    }

    public void reset() {
        this.statistics.clear();
    }

    public void handleStatisticIncrement(PlayerStatisticIncrementEvent event, BingoGame game) {
        if (game != null) {
            BingoParticipant player = game.getTeamManager().getPlayerAsParticipant(event.getPlayer());
            if (player != null && !player.sessionPlayer().isEmpty()) {
                BingoTeam team = player.getTeam();
                if (team != null) {
                    BingoStatistic stat = new BingoStatistic(event.getStatistic(), event.getEntityType(), event.getMaterial());
                    List<StatisticProgress> matchingStatistic = this.statistics
                        .stream()
                        .filter(progress -> progress.getParticipant().equals(player) && progress.getStatistic().equals(stat))
                        .toList();
                    if (matchingStatistic.size() == 1) {
                        matchingStatistic.getFirst().setProgress(event.getNewValue());
                    }

                    this.statistics.removeIf(StatisticProgress::done);
                }
            }
        }
    }

    public void setPlayerStatistic(BingoStatistic statistic, BingoParticipant player, int value) {
        if (!player.sessionPlayer().isEmpty()) {
            Player gamePlayer = player.sessionPlayer().get();
            if (statistic.hasMaterialComponent()) {
                gamePlayer.setStatistic(statistic.stat(), statistic.materialType(), value);
            } else if (statistic.hasEntityComponent()) {
                gamePlayer.setStatistic(statistic.stat(), statistic.entityType(), value);
            } else {
                gamePlayer.setStatistic(statistic.stat(), value);
            }
        }
    }
}
