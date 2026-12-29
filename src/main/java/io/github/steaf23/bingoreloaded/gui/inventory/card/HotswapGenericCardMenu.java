package io.github.steaf23.bingoreloaded.gui.inventory.card;

import io.github.steaf23.bingoreloaded.cards.CardSize;
import io.github.steaf23.bingoreloaded.cards.hotswap.HotswapTaskHolder;
import io.github.steaf23.bingoreloaded.settings.BingoGamemode;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import java.util.List;
import org.jetbrains.annotations.NotNull;

public class HotswapGenericCardMenu extends GenericCardMenu implements HotswapCardMenu {
    private List<HotswapTaskHolder> taskHolders;

    public HotswapGenericCardMenu(MenuBoard menuBoard, CardSize cardSize) {
        super(menuBoard, BingoGamemode.HOTSWAP, cardSize);
    }

    @Override
    public void updateTasks(List<GameTask> tasks) {
        super.updateTasks(this.taskHolders.stream().map(HotswapTaskHolder::getTask).toList());
    }

    @Override
    public void updateTaskHolders(List<HotswapTaskHolder> holders) {
        this.taskHolders = holders;
        this.updateTasks(null);
    }

    @Override
    public CardMenu copy() {
        return new HotswapGenericCardMenu(this.getMenuBoard(), this.size);
    }

    @NotNull
    @Override
    public ItemTemplate getItemFromTask(int taskIndex) {
        HotswapTaskHolder holder = this.taskHolders.get(taskIndex);
        return this.decorate(holder.getTask(), holder.convertToItem());
    }
}
