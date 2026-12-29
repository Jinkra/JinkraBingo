package io.github.steaf23.bingoreloaded.util.timer;

import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.event.CountdownTimerFinishedEvent;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;

public class CountdownTimer extends GameTimer {
    private final int startTime;
    public final int medThreshold;
    public final int lowThreshold;
    private final BingoSession session;

    public CountdownTimer(int seconds, BingoSession session) {
        this(seconds, 0, 0, session);
    }

    public CountdownTimer(int seconds, int medThreshold, int lowThreshold, BingoSession session) {
        this.medThreshold = medThreshold;
        this.lowThreshold = lowThreshold;
        this.startTime = seconds;
        this.session = session;
    }

    /** 加减剩余时间，最少留 1 秒。 */
    public void addTime(int seconds) {
        this.updateTime(Math.max(1L, this.getTime() + (long)seconds));
    }

    public int getStartTime() {
        return this.startTime;
    }

    @Override
    public void start() {
        this.updateTime((long)this.startTime);
        if (this.startTime == 0) {
            this.stop();
        } else {
            super.start();
        }
    }

    @Override
    protected void updateTime(long newTime) {
        super.updateTime(newTime);
        if (this.getTime() <= 0L) {
            CountdownTimerFinishedEvent event = new CountdownTimerFinishedEvent(this.session, this);
            Bukkit.getPluginManager().callEvent(event);
            this.stop();
        }
    }

    @Override
    public Component getTimeDisplayMessage(boolean asSeconds) {
        String timeString = asSeconds ? GameTimer.getSecondsString(this.getTime()) : GameTimer.getTimeAsString(this.getTime());
        NamedTextColor color = NamedTextColor.WHITE;
        if (this.getTime() <= (long)this.lowThreshold) {
            color = NamedTextColor.RED;
        } else if (this.getTime() <= (long)this.medThreshold) {
            color = NamedTextColor.GOLD;
        }

        return BingoMessage.TIME_LEFT.asPhrase(Component.text(timeString).color(color)).color(NamedTextColor.LIGHT_PURPLE).decorate(TextDecoration.BOLD);
    }

    @Override
    public int getStartDelay() {
        // start() 已经报过起始秒数，隔一秒再减
        return 20;
    }

    @Override
    public int getUpdateInterval() {
        return 20;
    }

    @Override
    public int getStep() {
        return -1;
    }
}
