package io.github.steaf23.bingoreloaded.cards;

import io.github.steaf23.bingoreloaded.gui.inventory.card.CardMenu;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.jetbrains.annotations.NotNull;

public class BingoTaskCard extends TaskCard {
    public BingoTaskCard(@NotNull CardMenu menu, CardSize size) {
        super(menu, size);
    }

    @Override
    public boolean hasTeamWon(BingoTeam team) {
        List<GameTask> allTasks = this.getTasks();

        for (int y = 0; y < this.size.size; y++) {
            boolean completedRow = true;
            boolean completedCol = true;

            for (int x = 0; x < this.size.size; x++) {
                int indexRow = this.size.size * y + x;
                Optional<BingoParticipant> completedBy = allTasks.get(indexRow).getCompletedBy();
                if (completedBy.isEmpty() || !team.getMembers().contains(completedBy.get())) {
                    completedRow = false;
                }

                int indexCol = this.size.size * x + y;
                completedBy = allTasks.get(indexCol).getCompletedBy();
                if (completedBy.isEmpty() || !team.getMembers().contains(completedBy.get())) {
                    completedCol = false;
                }
            }

            if (completedRow || completedCol) {
                return true;
            }
        }

        boolean completedDiagonal1 = true;

        for (int idx = 0; idx < this.size.fullCardSize; idx += this.size.size + 1) {
            Optional<BingoParticipant> completedByx = allTasks.get(idx).getCompletedBy();
            if (completedByx.isEmpty() || !team.getMembers().contains(completedByx.get())) {
                completedDiagonal1 = false;
                break;
            }
        }

        boolean completedDiagonal2 = true;

        for (int idxx = 0; idxx < this.size.fullCardSize; idxx += this.size.size - 1) {
            if (idxx != 0 && idxx != this.size.fullCardSize - 1) {
                Optional<BingoParticipant> completedByx = allTasks.get(idxx).getCompletedBy();
                if (completedByx.isEmpty() || !team.getMembers().contains(completedByx.get())) {
                    completedDiagonal2 = false;
                    break;
                }
            }
        }

        return completedDiagonal1 || completedDiagonal2;
    }

    public BingoTaskCard copy() {
        BingoTaskCard card = new BingoTaskCard(this.menu.copy(), this.size);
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
