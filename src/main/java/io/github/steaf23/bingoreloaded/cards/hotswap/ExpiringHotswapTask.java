package io.github.steaf23.bingoreloaded.cards.hotswap;

import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import io.github.steaf23.bingoreloaded.util.timer.GameTimer;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import io.github.steaf23.playerdisplay.util.ExtraMath;
import io.github.steaf23.playerdisplay.util.TextColorGradient;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

public class ExpiringHotswapTask implements HotswapTaskHolder {
    public GameTask task;
    public int expirationTimeSeconds;
    public int recoveryTime;
    public int currentTime;
    public boolean recovering;
    private final boolean showExpirationAsDurability;
    private static final TextColorGradient EXPIRATION_GRADIENT = new TextColorGradient()
        .addColor(TextColor.fromHexString("#ffd200"), 0.0F)
        .addColor(TextColor.fromHexString("#e85e21"), 0.5F)
        .addColor(TextColor.fromHexString("#750e0e"), 0.8F)
        .addColor(NamedTextColor.DARK_GRAY, 1.0F);

    public ExpiringHotswapTask(GameTask task, int expirationTimeMinutes, int recoverTime, boolean showExpirationAsDurability) {
        this.task = task;
        this.expirationTimeSeconds = expirationTimeMinutes;
        this.recoveryTime = recoverTime;
        this.currentTime = expirationTimeMinutes;
        this.recovering = false;
        this.showExpirationAsDurability = showExpirationAsDurability;
    }

    @Override
    public ItemTemplate convertToItem() {
        ItemTemplate item = this.task.toItem();
        if (this.isRecovering()) {
            item.addDescription(
                "time",
                1,
                BingoMessage.HOTSWAP_RECOVER.asPhrase(GameTimer.getTimeAsComponent((long)this.currentTime)).color(TextColor.fromHexString("#5cb1ff"))
            );
        } else {
            item.addDescription(
                "time", 1, BingoMessage.HOTSWAP_EXPIRE.asPhrase(GameTimer.getTimeAsComponent((long)this.currentTime)).color(this.getColorForExpirationTime())
            );
            if (this.showExpirationAsDurability) {
                item.setMaxDamage(this.expirationTimeSeconds);
                item.setDamage(this.currentTime);
            }
        }

        return item;
    }

    @Override
    public void startRecovering() {
        this.recovering = true;
        this.currentTime = this.recoveryTime;
    }

    @Override
    public void updateTaskTime() {
        this.currentTime--;
    }

    @Override
    public int getCurrentTime() {
        return this.currentTime;
    }

    @Override
    public float getTimeLeft() {
        return (float)this.currentTime / Math.max(1, this.recovering ? this.recoveryTime : this.expirationTimeSeconds);
    }

    @Override
    public GameTask getTask() {
        return this.task;
    }

    @Override
    public boolean isRecovering() {
        return this.recovering;
    }

    private TextColor getColorForExpirationTime() {
        return EXPIRATION_GRADIENT.sample(ExtraMath.map((float)this.currentTime, 0.0F, (float)this.expirationTimeSeconds, 1.0F, 0.0F));
    }
}
