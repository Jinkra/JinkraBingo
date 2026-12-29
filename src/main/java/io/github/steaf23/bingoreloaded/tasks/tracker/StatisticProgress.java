package io.github.steaf23.bingoreloaded.tasks.tracker;

import io.github.steaf23.bingoreloaded.event.BingoStatisticCompletedEvent;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.tasks.BingoStatistic;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class StatisticProgress {
    private final BingoStatistic statistic;
    private final BingoParticipant player;
    private int progressLeft;
    private int previousGlobalProgress;

    public StatisticProgress(BingoStatistic statistic, BingoParticipant player, int targetScore) {
        this.statistic = statistic;
        this.player = player;
        this.progressLeft = targetScore;
        if (statistic.getCategory() == BingoStatistic.StatisticCategory.TRAVEL) {
            this.progressLeft *= 1000;
        }

        this.previousGlobalProgress = 0;
    }

    public boolean done() {
        return this.progressLeft <= 0;
    }

    public void updatePeriodicProgress() {
        if (!this.statistic.getsUpdatedWithIncrementEvent()) {
            int newProgress = this.getParticipantTotalScore();
            this.setProgress(newProgress);
        }
    }

    public void setProgress(int newProgress) {
        int progressDelta = newProgress - this.previousGlobalProgress;
        this.progressLeft -= Math.max(0, progressDelta);
        this.previousGlobalProgress = newProgress;
        if (this.done()) {
            BingoStatisticCompletedEvent event = new BingoStatisticCompletedEvent(this.statistic, this.player);
            Bukkit.getPluginManager().callEvent(event);
        }
    }

    public int getParticipantTotalScore() {
        Player gamePlayer = this.player.sessionPlayer().orElse(null);
        if (gamePlayer == null) {
            return 0;
        } else {
            int value;
            if (this.statistic.hasMaterialComponent()) {
                value = gamePlayer.getStatistic(this.statistic.stat(), this.statistic.materialType());
            } else if (this.statistic.hasEntityComponent()) {
                value = gamePlayer.getStatistic(this.statistic.stat(), this.statistic.entityType());
            } else {
                value = gamePlayer.getStatistic(this.statistic.stat());
            }

            return value;
        }
    }

    public BingoStatistic getStatistic() {
        return this.statistic;
    }

    public int getProgressLeft() {
        return this.progressLeft;
    }

    public BingoParticipant getParticipant() {
        return this.player;
    }
}
