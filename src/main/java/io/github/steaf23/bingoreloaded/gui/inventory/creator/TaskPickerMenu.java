package io.github.steaf23.bingoreloaded.gui.inventory.creator;

import io.github.steaf23.bingoreloaded.data.BingoCardData;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import io.github.steaf23.bingoreloaded.tasks.data.ItemTask;
import io.github.steaf23.bingoreloaded.tasks.data.StatisticTask;
import io.github.steaf23.bingoreloaded.tasks.data.TaskData;
import io.github.steaf23.playerdisplay.PlayerDisplay;
import io.github.steaf23.playerdisplay.inventory.FilterType;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.PaginatedSelectionMenu;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.inventory.InventoryClickEvent;

public class TaskPickerMenu extends PaginatedSelectionMenu {
    private final String listName;
    protected static final Component[] SELECTED_LORE = createSelectedLore();
    protected static final Component[] UNSELECTED_LORE = createUnselectedLore();

    public TaskPickerMenu(MenuBoard manager, String title, List<GameTask> options, String listName) {
        super(manager, Component.text(title), asPickerItems(options), FilterType.DISPLAY_NAME);
        this.listName = listName;
        this.setMaxStackSizeOverride(64);
    }

    @Override
    public void onOptionClickedDelegate(InventoryClickEvent event, ItemTemplate clickedOption, HumanEntity player) {
        switch (event.getClick()) {
            case LEFT:
                this.incrementItemCount(clickedOption, 1);
                break;
            case SHIFT_LEFT:
                this.incrementItemCount(clickedOption, 10);
                break;
            case RIGHT:
                this.decrementItemCount(clickedOption, 1);
                break;
            case SHIFT_RIGHT:
                this.decrementItemCount(clickedOption, 10);
        }
    }

    public void incrementItemCount(ItemTemplate item, int by) {
        boolean alreadySelected = this.getSelectedItems().contains(item);
        int newAmount = item.getAmount();
        if (alreadySelected) {
            newAmount = Math.min(64, newAmount + by);
            if (newAmount == item.getAmount()) {
                return;
            }
        }

        TaskData newData = GameTask.fromItem(item.buildItem()).data;
        ItemTemplate newItem = getUpdatedTaskItem(newData, true, newAmount).copyToSlot(item.getSlot());
        this.replaceItem(newItem, newItem.getSlot());
        this.selectItem(newItem, true);
    }

    public void decrementItemCount(ItemTemplate item, int by) {
        boolean deselect = false;
        if (this.getSelectedItems().contains(item)) {
            if (item.getAmount() == 1) {
                deselect = true;
            }

            int newAmount = item.getAmount();
            if (!deselect) {
                newAmount = Math.max(1, newAmount - by);
            }

            TaskData newData = GameTask.fromItem(item.buildItem()).data;
            ItemTemplate newItem = getUpdatedTaskItem(newData, !deselect, newAmount).copyToSlot(item.getSlot());
            this.replaceItem(newItem, newItem.getSlot());
            this.selectItem(newItem, !deselect);
        }
    }

    @Override
    public void beforeOpening(HumanEntity player) {
        super.beforeOpening(player);
        BingoCardData cardsData = new BingoCardData();
        Set<TaskData> tasks = cardsData.lists().getTasks(this.listName, true, true);

        for (ItemTemplate item : this.getAllItems()) {
            TaskData itemData = GameTask.fromItem(item.buildItem()).data;
            TaskData savedTask = null;

            for (TaskData t : tasks) {
                if (t.isTaskEqual(itemData)) {
                    savedTask = t;
                    break;
                }
            }

            if (savedTask != null) {
                int count = savedTask.getRequiredAmount();
                ItemTemplate newItem = getUpdatedTaskItem(itemData, true, count);
                this.replaceItem(newItem, item);
                this.selectItem(newItem, true);
            }
        }
    }

    @Override
    public void beforeClosing(HumanEntity player) {
        super.beforeClosing(player);
        BingoCardData cardsData = new BingoCardData();
        cardsData.lists()
            .saveTasksFromGroup(
                this.listName,
                this.getAllItems().stream().map(item -> GameTask.fromItem(item.buildItem()).data).collect(Collectors.toList()),
                this.getSelectedItems().stream().map(item -> GameTask.fromItem(item.buildItem()).data).collect(Collectors.toList())
            );
    }

    public static List<ItemTemplate> asPickerItems(List<GameTask> tasks) {
        List<ItemTemplate> result = new ArrayList<>();
        tasks.forEach(task -> {
            ItemTemplate item = getUpdatedTaskItem(task.data, false, 1);
            item.setGlowing(false);
            result.add(item);
        });
        return result;
    }

    private static ItemTemplate getUpdatedTaskItem(TaskData old, boolean selected, int newCount) {
        TaskData newData = old;
        if (selected) {
            if (newData instanceof StatisticTask statisticTask) {
                newData = new StatisticTask(statisticTask.statistic(), newCount);
            }

            if (newData instanceof ItemTask itemTask) {
                newData = new ItemTask(itemTask.material(), newCount);
            }
        }

        GameTask newTask = new GameTask(newData, GameTask.TaskDisplayMode.NON_ITEMS_UNIQUE);
        ItemTemplate item = newTask.toItem();
        item.setAction(null);
        Component[] addedLore;
        if (selected) {
            addedLore = SELECTED_LORE;
        } else {
            addedLore = UNSELECTED_LORE;
        }

        item.setLore(newTask.data.getItemDescription());
        item.addDescription("selected", 5, addedLore);
        return item;
    }

    private static Component[] createSelectedLore() {
        return new Component[]{PlayerDisplay.MINI_BUILDER.deserialize("<white><italic> - <dark_purple>This task has been added to the list")};
    }

    private static Component[] createUnselectedLore() {
        return new Component[]{
            PlayerDisplay.MINI_BUILDER.deserialize("<white><italic> - <gray>Click to make this task"),
            Component.text("   appear on bingo cards", NamedTextColor.GRAY, TextDecoration.ITALIC)
        };
    }
}
