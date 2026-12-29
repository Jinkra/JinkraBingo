package io.github.steaf23.bingoreloaded.cards;

import io.github.steaf23.bingoreloaded.gui.inventory.card.CardMenu;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.slatt.SlattScoring;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import java.util.ArrayList;
import java.util.List;
import org.jetbrains.annotations.NotNull;

/** 比分模式和连线模式的卡片，每队一张。 */
public class BingoTaskCard extends TaskCard {
    private final int lineGoal;

    public BingoTaskCard(@NotNull CardMenu menu, CardSize size, int lineGoal) {
        super(menu, size);
        this.lineGoal = lineGoal;
    }

    @Override
    public boolean hasTeamWon(BingoTeam team) {
        return this.countLines(team) >= this.lineGoal;
    }

    public int countLines(BingoTeam team) {
        return (int)SlattScoring.lineIds(this.size.size).stream().filter(line -> this.lineProgress(team, line) == this.size.size).count();
    }

    /** 还没连成的线里，最接近的那条完成了几格。 */
    public int bestOpenLine(BingoTeam team) {
        return SlattScoring.lineIds(this.size.size).stream().mapToInt(line -> this.lineProgress(team, line)).filter(done -> done < this.size.size).max().orElse(0);
    }

    private int lineProgress(BingoTeam team, String line) {
        List<GameTask> tasks = this.getTasks();
        return (int)SlattScoring.lineCells(line, this.size.size).stream().filter(cell -> cell < tasks.size() && tasks.get(cell).isCompletedBy(team)).count();
    }

    public BingoTaskCard copy() {
        BingoTaskCard card = new BingoTaskCard(this.menu.copy(), this.size, this.lineGoal);
        List<GameTask> newTasks = new ArrayList<>();

        for (GameTask slot : this.getTasks()) {
            newTasks.add(slot.copy());
        }

        card.setTasks(newTasks);
        return card;
    }

    @Override
    public boolean canGenerateSeparateCards() {
        return true;
    }
}
