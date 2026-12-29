package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.bingoreloaded.cards.TaskCard;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import io.github.steaf23.bingoreloaded.tasks.data.ItemTask;
import java.util.HashSet;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class SlattItemWatcher {
    private SlattItemWatcher() {
    }

    public static Set<Material> syncTeam(BingoTeam team, SlattScoring scoring, long gameTime) {
        TaskCard card = team.getCard().orElse(null);
        if (card == null) {
            return Set.of();
        } else {
            Set<Material> required = new HashSet<>();

            for (GameTask task : card.getTasks()) {
                if (task.type == GameTask.TaskType.ITEM && task.isCompleted()) {
                    BingoParticipant completer = task.getCompletedBy().orElse(null);
                    if (completer != null && completer.getTeam() == team) {
                        required.add(((ItemTask)task.data).material());
                    }
                }
            }

            if (required.isEmpty()) {
                return Set.of();
            } else {
                Set<Material> present = new HashSet<>();

                for (BingoParticipant member : team.getMembers()) {
                    Player player = member.sessionPlayer().orElse(null);
                    if (player != null) {
                        for (ItemStack stack : player.getInventory().getContents()) {
                            if (stack != null && required.contains(stack.getType())) {
                                present.add(stack.getType());
                            }
                        }
                    }
                }

                Set<Material> lost = new HashSet<>();

                for (Material material : required) {
                    if (present.contains(material)) {
                        scoring.gainItem(team, material);
                    } else if (scoring.loseItem(team, material, gameTime)) {
                        lost.add(material);
                    }
                }

                return lost;
            }
        }
    }

    public static record LossEvent(BingoTeam team, Material material) {
    }
}
