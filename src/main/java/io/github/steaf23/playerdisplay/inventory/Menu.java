package io.github.steaf23.playerdisplay.inventory;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;

public interface Menu {
    Component INPUT_LEFT_CLICK = inputButtonText(Component.keybind("key.attack"));
    Component INPUT_RIGHT_CLICK = inputButtonText(Component.keybind("key.use"));
    Component INPUT_SHIFT_CLICK = inputButtonText(Component.keybind("Hold Shift"));

    MenuBoard getMenuBoard();

    void beforeOpening(HumanEntity var1);

    boolean onClick(InventoryClickEvent var1, HumanEntity var2, int var3, ClickType var4);

    boolean onDrag(InventoryDragEvent var1);

    void beforeClosing(HumanEntity var1);

    default boolean openOnce() {
        return false;
    }

    static Component inputButtonText(Component buttonText) {
        return Component.text()
            .append(Component.text("<").color(NamedTextColor.DARK_GRAY))
            .append(buttonText.color(NamedTextColor.GRAY))
            .append(Component.text(">").color(NamedTextColor.DARK_GRAY))
            .append(Component.text(": ").color(NamedTextColor.WHITE))
            .build();
    }

    @NotNull
    Inventory getInventory();
}
