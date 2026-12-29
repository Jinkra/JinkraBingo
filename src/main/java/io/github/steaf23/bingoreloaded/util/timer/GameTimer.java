package io.github.steaf23.bingoreloaded.util.timer;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;

public abstract class GameTimer {
    private final List<Consumer<Long>> notifiers;
    private long time = 0L;
    private BukkitTask task = null;

    public abstract Component getTimeDisplayMessage(boolean var1);

    public abstract int getStartDelay();

    public abstract int getUpdateInterval();

    public abstract int getStep();

    public GameTimer() {
        this.notifiers = new ArrayList<>();
    }

    public void start() {
        this.schedule(this.getStartDelay());
    }

    /** 从停下的时间接着走。 */
    public void resume() {
        this.schedule(this.getUpdateInterval());
    }

    private void schedule(int delay) {
        this.stop();
        this.task = Bukkit.getScheduler()
            .runTaskTimer(
                BingoReloaded.getPlugin(BingoReloaded.class),
                () -> this.updateTime(this.time + (long)this.getStep()),
                (long)delay,
                (long)this.getUpdateInterval()
            );
    }

    public long pause() {
        return this.getTime();
    }

    public long stop() {
        try {
            if (this.task != null) {
                this.task.cancel();
            }
        } catch (IllegalStateException var2) {
            ConsoleMessenger.bug("A Timer couldn't be stopped since it never started!", this);
            return -1L;
        }

        this.task = null;
        return this.getTime();
    }

    public long getTime() {
        return this.time;
    }

    protected void updateTime(long newTime) {
        this.time = newTime;

        for (Consumer<Long> notifier : this.notifiers) {
            notifier.accept(newTime);
        }
    }

    public static String getTimeAsString(long seconds) {
        seconds = Math.max(seconds, 0L);
        if (seconds >= 60L) {
            long minutes = seconds / 60L % 60L;
            if (seconds >= 3600L) {
                long hours = seconds / 3600L;
                return String.format("%02d:%02d:%02d", hours, minutes, seconds % 60L);
            } else {
                return String.format("%02d:%02d", minutes, seconds % 60L);
            }
        } else {
            return String.format("00:%02d", seconds % 60L);
        }
    }

    public static Component getTimeAsComponent(long seconds) {
        return Component.text(getTimeAsString(seconds));
    }

    public static String getSecondsString(long seconds) {
        return String.format("%d", seconds);
    }

    public void addNotifier(Consumer<Long> notifier) {
        this.notifiers.add(notifier);
    }

    public boolean isRunning() {
        return this.task != null && !this.task.isCancelled();
    }
}
