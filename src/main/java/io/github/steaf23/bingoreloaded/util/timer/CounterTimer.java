package io.github.steaf23.bingoreloaded.util.timer;

import io.github.steaf23.bingoreloaded.data.BingoMessage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

public class CounterTimer extends GameTimer {
    @Override
    public Component getTimeDisplayMessage(boolean asSeconds) {
        String timeString = asSeconds ? GameTimer.getSecondsString(this.getTime()) : GameTimer.getTimeAsString(this.getTime());
        return BingoMessage.DURATION.asPhrase(Component.text(timeString).color(NamedTextColor.WHITE)).color(NamedTextColor.AQUA).decorate(TextDecoration.BOLD);
    }

    @Override
    public int getStartDelay() {
        return 0;
    }

    @Override
    public int getUpdateInterval() {
        return 20;
    }

    @Override
    public int getStep() {
        return 1;
    }
}
