package io.github.steaf23.bingoreloaded.player;

import io.github.steaf23.bingoreloaded.cards.TaskCard;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.gui.inventory.EffectOptionFlags;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.settings.PlayerKit;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import java.util.EnumSet;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.audience.ForwardingAudience.Single;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.map.MapRenderer;
import org.jetbrains.annotations.Nullable;

public interface BingoParticipant extends Single {
    BingoSession getSession();

    @Nullable
    BingoTeam getTeam();

    void setTeam(@Nullable BingoTeam var1);

    UUID getId();

    Optional<Player> sessionPlayer();

    String getName();

    Component getDisplayName();

    void showDeathMatchTask(GameTask var1);

    void showCard(GameTask var1);

    boolean alwaysActive();

    default int getAmountOfTaskCompleted() {
        if (this.getTeam() == null) {
            return 0;
        } else {
            Optional<TaskCard> card = this.getTeam().getCard();
            return card.<Integer>map(taskCard -> taskCard.getCompleteCount(this)).orElse(0);
        }
    }

    default Optional<TaskCard> getCard() {
        return this.getTeam() == null ? Optional.empty() : this.getTeam().getCard();
    }

    void giveBingoCard(int var1, @Nullable MapRenderer var2);

    void giveEffects(EnumSet<EffectOptionFlags> var1, int var2);

    void takeEffects(boolean var1);

    void giveKit(PlayerKit var1);
}
