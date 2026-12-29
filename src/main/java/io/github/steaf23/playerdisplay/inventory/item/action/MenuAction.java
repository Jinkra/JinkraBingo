package io.github.steaf23.playerdisplay.inventory.item.action;

import io.github.steaf23.playerdisplay.inventory.Menu;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.inventory.ClickType;
import org.jetbrains.annotations.NotNull;

public abstract class MenuAction {
    protected ItemTemplate item;

    public void setItem(@NotNull ItemTemplate item) {
        this.item = item;
    }

    public abstract void use(MenuAction.ActionArguments var1);

    public static record ActionArguments(Menu menu, HumanEntity player, ClickType clickType) {
    }
}
