package io.github.steaf23.bingoreloaded.cards.hotswap;

import io.github.steaf23.bingoreloaded.tasks.GameTask;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;

public interface HotswapTaskHolder {
    GameTask getTask();

    boolean isRecovering();

    void startRecovering();

    void updateTaskTime();

    int getCurrentTime();

    /** 剩余时间占多少，0 到 1；没有在计时返回 -1。 */
    float getTimeLeft();

    ItemTemplate convertToItem();
}
