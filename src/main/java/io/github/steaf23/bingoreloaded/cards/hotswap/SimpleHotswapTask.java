package io.github.steaf23.bingoreloaded.cards.hotswap;

import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import io.github.steaf23.bingoreloaded.util.timer.GameTimer;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import net.kyori.adventure.text.format.TextColor;

public class SimpleHotswapTask implements HotswapTaskHolder {
    int currentTime;
    private final int recoveryTime;
    private final GameTask task;
    boolean recovering = false;

    public SimpleHotswapTask(GameTask task, int recoveryTime) {
        this.task = task;
        this.currentTime = recoveryTime;
        this.recoveryTime = recoveryTime;
    }

    @Override
    public GameTask getTask() {
        return this.task;
    }

    @Override
    public boolean isRecovering() {
        return this.recovering;
    }

    @Override
    public void startRecovering() {
        this.recovering = true;
    }

    @Override
    public void updateTaskTime() {
        if (this.recovering) {
            this.currentTime--;
        }
    }

    @Override
    public int getCurrentTime() {
        return this.currentTime;
    }

    @Override
    public float getTimeLeft() {
        return this.recovering ? (float)this.currentTime / Math.max(1, this.recoveryTime) : -1.0F;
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
        }

        return item;
    }
}
