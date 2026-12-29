package io.github.steaf23.bingoreloaded.cards;

import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.gui.inventory.card.CardMenu;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import io.github.steaf23.bingoreloaded.tasks.TaskGenerator;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public abstract class TaskCard {
    public final CardSize size;
    private final List<GameTask> tasks;
    protected final CardMenu menu;

    public TaskCard(CardMenu menu, CardSize size) {
        this.size = size;
        this.tasks = new ArrayList<>();
        this.menu = menu;
        menu.setInfo(BingoMessage.INFO_REGULAR_NAME.asPhrase(), BingoMessage.INFO_REGULAR_DESC.asMultiline());
    }

    public abstract boolean hasTeamWon(BingoTeam var1);

    public abstract TaskCard copy();

    public abstract boolean canGenerateSeparateCards();

    public void generateCard(TaskGenerator.GeneratorSettings settings) {
        this.setTasks(TaskGenerator.generateCardTasks(settings));
    }

    public void showInventory(Player player) {
        this.menu.updateTasks(this.getTasks());
        this.menu.open(player);
    }

    public List<GameTask> getTasks() {
        return this.tasks;
    }

    public CardMenu getMenu() {
        return this.menu;
    }

    public void setTasks(List<GameTask> tasks) {
        this.tasks.clear();
        this.tasks.addAll(tasks);
        this.menu.updateTasks(tasks);
    }

    public int getCompleteCount(@NotNull BingoTeam team) {
        int count = 0;

        for (GameTask task : this.getTasks()) {
            if (task.getCompletedBy().isPresent() && team.getMembers().contains(task.getCompletedBy().get())) {
                count++;
            }
        }

        return count;
    }

    public int getCompleteCount(@NotNull BingoParticipant participant) {
        return (int)this.getTasks()
            .stream()
            .filter(t -> t.getCompletedBy().isPresent() && t.getCompletedBy().get().getId().equals(participant.getId()))
            .count();
    }

    public void handleTaskCompleted(BingoParticipant player, GameTask task, long timeSeconds) {
    }
}
