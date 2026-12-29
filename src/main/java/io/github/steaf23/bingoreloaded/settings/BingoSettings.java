package io.github.steaf23.bingoreloaded.settings;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.cards.CardSize;
import io.github.steaf23.bingoreloaded.gui.inventory.EffectOptionFlags;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.util.EnumSet;
import net.kyori.adventure.key.Keyed;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;

public record BingoSettings(
    String card,
    BingoGamemode mode,
    CardSize size,
    int seed,
    PlayerKit kit,
    EnumSet<EffectOptionFlags> effects,
    int maxTeamSize,
    BingoSettings.CountdownType countdownType,
    int countdownDuration,
    int hotswapGoal,
    boolean expireHotswapTasks,
    int completeGoal,
    boolean differentCardPerTeam,
    int winScore,
    int lineGoal
) {
    /** 实际要连几条线，不超过卡片上的总线数。 */
    public int effectiveLineGoal() {
        return Math.min(this.lineGoal, this.size.size * 2 + 2);
    }

    public boolean useCountdown() {
        return this.countdownType == BingoSettings.CountdownType.TIME_LIMIT || this.countdownType == BingoSettings.CountdownType.DURATION;
    }

    public boolean useScoreAsWinCondition() {
        return this.countdownType == BingoSettings.CountdownType.DISABLED || this.countdownType == BingoSettings.CountdownType.TIME_LIMIT;
    }

    public static enum CountdownType implements Keyed {
        DISABLED(new NamespacedKey(BingoReloaded.getInstance(), "countdown_type.disabled")),
        DURATION(new NamespacedKey(BingoReloaded.getInstance(), "countdown_type.duration")),
        TIME_LIMIT(new NamespacedKey(BingoReloaded.getInstance(), "countdown_type.time_limit"));

        private final NamespacedKey key;

        private CountdownType(NamespacedKey key) {
            this.key = key;
        }

        @NotNull
        public NamespacedKey key() {
            return this.key;
        }

        public static BingoSettings.CountdownType fromNamespace(NamespacedKey key) {
            if (key.equals(DISABLED.key())) {
                return DISABLED;
            } else if (key.equals(DURATION.key())) {
                return DURATION;
            } else if (key.equals(TIME_LIMIT.key())) {
                return TIME_LIMIT;
            } else {
                ConsoleMessenger.bug("Unimplemented Countdown type when converting namespace", BingoSettings.CountdownType.class);
                return DISABLED;
            }
        }
    }
}
