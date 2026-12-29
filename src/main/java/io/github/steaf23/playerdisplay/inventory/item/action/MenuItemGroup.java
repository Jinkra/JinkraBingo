package io.github.steaf23.playerdisplay.inventory.item.action;

import io.github.steaf23.playerdisplay.inventory.Menu;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;

public class MenuItemGroup {
    public final List<ItemTemplate> items = new ArrayList<>();

    public boolean handleClick(Menu menu, InventoryClickEvent event, HumanEntity player, int clickedSlot, ClickType clickType) {
        for (ItemTemplate item : new ArrayList<>(this.items)) {
            if (item.getSlot() == clickedSlot) {
                item.useItem(new MenuAction.ActionArguments(menu, player, clickType));
                event.getInventory().setItem(item.getSlot(), item.buildItem());
            }
        }

        return true;
    }

    public void addItem(ItemTemplate item) {
        this.items.removeIf(i -> i.getSlot() == item.getSlot());
        this.items.add(item);
    }
}
