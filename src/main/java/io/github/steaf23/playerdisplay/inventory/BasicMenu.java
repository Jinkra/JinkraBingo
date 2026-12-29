package io.github.steaf23.playerdisplay.inventory;

import io.github.steaf23.playerdisplay.PlayerDisplay;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import io.github.steaf23.playerdisplay.inventory.item.action.MenuAction;
import io.github.steaf23.playerdisplay.inventory.item.action.MenuItemGroup;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class BasicMenu implements Menu {
    public static Component pluginTitlePrefix = Component.empty();
    public static ItemTemplate BLANK = new ItemTemplate(Material.BLACK_STAINED_GLASS_PANE, null).addMetaModifier(meta -> {
        meta.setHideTooltip(true);
        return meta;
    });
    private final Inventory inventory;
    private final MenuBoard manager;
    private int maxStackSizeOverride = -1;
    private final MenuItemGroup itemGroup;
    private Component title;
    private boolean openOnce;

    protected static Component applyTitleFormat(Component to) {
        return to.color(NamedTextColor.GOLD).decorate(TextDecoration.BOLD);
    }

    protected static Component applyTitleFormat(String to) {
        return ((TextComponent)Component.text(to).color(NamedTextColor.GOLD)).decorate(TextDecoration.BOLD);
    }

    public BasicMenu(MenuBoard manager, Component initialTitle, int rows) {
        this(manager, Bukkit.createInventory(null, rows * 9, Component.text().append(pluginTitlePrefix).append(initialTitle).build()));
        this.title = initialTitle;
    }

    /** 标题原样显示，不加插件前缀。 */
    protected BasicMenu(MenuBoard manager, int rows, Component plainTitle) {
        this(manager, Bukkit.createInventory(null, rows * 9, plainTitle));
        this.title = plainTitle;
    }

    public BasicMenu(MenuBoard manager, Component initialTitle, boolean usePrefix) {
        this(
            manager,
            Bukkit.createInventory(null, 54, (Component)(usePrefix ? Component.text().append(pluginTitlePrefix).append(initialTitle).build() : initialTitle))
        );
        this.title = Component.empty();
    }

    public BasicMenu(MenuBoard manager, Component initialTitle, InventoryType type) {
        this(manager, Bukkit.createInventory(null, type, Component.text().append(pluginTitlePrefix).append(initialTitle).build()));
        this.title = initialTitle;
    }

    private BasicMenu(MenuBoard manager, Inventory inventory) {
        this.inventory = inventory;
        this.manager = manager;
        this.itemGroup = new MenuItemGroup();
    }

    public void open(HumanEntity player) {
        this.manager.open(this, player);
    }

    public void open(HumanEntity player, boolean openOnce) {
        this.setOpenOnce(openOnce);
        this.manager.open(this, player);
    }

    public void close(HumanEntity player) {
        this.manager.close(this, player);
    }

    public void reopen(HumanEntity player) {
        Bukkit.getScheduler().runTask(PlayerDisplay.getPlugin(), t -> this.beforeOpening(player));
    }

    @Nullable
    public ItemTemplate getItemAtSlot(int slot) {
        for (ItemTemplate item : this.itemGroup.items) {
            if (item.getSlot() == slot) {
                return item;
            }
        }

        return null;
    }

    public BasicMenu addItem(@NotNull ItemTemplate item, boolean replaceExisting) {
        if (this.maxStackSizeOverride != -1) {
            this.getInventory().setMaxStackSize(this.maxStackSizeOverride);
        }

        if (!replaceExisting && this.getInventory().getItem(item.getSlot()) != null) {
            return this;
        } else {
            this.itemGroup.addItem(item);
            this.getInventory().setItem(item.getSlot(), item.buildItem());
            return this;
        }
    }

    public BasicMenu addItem(@NotNull ItemTemplate item) {
        return this.addItem(item, true);
    }

    public BasicMenu addAction(@NotNull ItemTemplate item, final Consumer<MenuAction.ActionArguments> action) {
        MenuAction menuAction = new MenuAction() {
            @Override
            public void use(MenuAction.ActionArguments arguments) {
                action.accept(arguments);
            }
        };
        item.setAction(menuAction);
        this.addItem(item);
        return this;
    }

    public BasicMenu addAction(@NotNull ItemTemplate item, MenuAction action) {
        item.setAction(action);
        this.addItem(item);
        return this;
    }

    public BasicMenu addCloseAction(@NotNull ItemTemplate item) {
        item.setAction(new MenuAction() {
            @Override
            public void use(MenuAction.ActionArguments arguments) {
                BasicMenu.this.close(arguments.player());
            }
        });
        this.addItem(item);
        return this;
    }

    public void addItems(@NotNull ItemTemplate... items) {
        for (ItemTemplate item : items) {
            this.addItem(item);
        }
    }

    public BasicMenu removeItem(int slotIdx) {
        this.itemGroup.items.removeIf(item -> item.getSlot() == slotIdx);
        this.getInventory().setItem(slotIdx, null);
        return this;
    }

    protected void setMaxStackSizeOverride(int maxValue) {
        this.maxStackSizeOverride = Math.min(64, Math.max(1, maxValue));
    }

    @Override
    public MenuBoard getMenuBoard() {
        return this.manager;
    }

    @Override
    public void beforeOpening(HumanEntity player) {
    }

    @Override
    public boolean onClick(InventoryClickEvent event, HumanEntity player, int clickedSlot, ClickType clickType) {
        return this.itemGroup.handleClick(this, event, player, clickedSlot, clickType);
    }

    @Override
    public boolean onDrag(InventoryDragEvent event) {
        return true;
    }

    @Override
    public void beforeClosing(HumanEntity player) {
    }

    @NotNull
    @Override
    public Inventory getInventory() {
        return this.inventory;
    }

    @Override
    public String toString() {
        return "BasicMenu{" + this.title + "}";
    }

    public void setOpenOnce(boolean value) {
        this.openOnce = value;
    }

    @Override
    public boolean openOnce() {
        return this.openOnce;
    }
}
