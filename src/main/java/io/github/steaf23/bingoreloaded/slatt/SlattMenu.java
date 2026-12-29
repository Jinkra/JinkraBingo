package io.github.steaf23.bingoreloaded.slatt;

import org.jetbrains.annotations.Nullable;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.Sound;
import io.github.steaf23.playerdisplay.PlayerDisplay;
import io.github.steaf23.playerdisplay.inventory.BasicMenu;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import java.util.HashSet;
import java.util.Set;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;

/** 新样式菜单的底子：打开期间每秒重画一次，空格子自动补上底板。每次打开都新建一个。 */
public abstract class SlattMenu extends BasicMenu {
    protected final int rows;
    protected Player viewer;
    private final Set<Integer> drawn = new HashSet<>();
    private BukkitTask ticker;

    protected SlattMenu(MenuBoard board, String page, int rows) {
        this(board, SlattUi.title(page), rows);
    }

    protected SlattMenu(MenuBoard board, Component title, int rows) {
        super(board, rows, title);
        this.rows = rows;
    }

    /** 画出当前内容，没画到的格子由底板填满。 */
    protected abstract void draw();

    protected final void refresh() {
        if (this.viewer == null) {
            return;
        }

        this.drawn.clear();
        this.draw();
        int size = this.rows * 9;

        for (int slot = 0; slot < size; slot++) {
            if (!this.drawn.contains(slot)) {
                boolean edge = slot < 9 || slot >= size - 9;
                boolean corner = edge && (slot % 9 == 0 || slot % 9 == 8);
                Material pane = corner ? Material.ORANGE_STAINED_GLASS_PANE : edge ? Material.BLACK_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE;
                super.addItem(SlattUi.pane(slot, pane), true);
            }
        }
    }

    @Override
    public BasicMenu addItem(@NotNull ItemTemplate item, boolean replaceExisting) {
        this.drawn.add(item.getSlot());
        return super.addItem(item, replaceExisting);
    }

    /** 原样显示一个物品，只能看。空的就留一个空格子。 */
    protected void addStack(int slot, @Nullable ItemStack stack) {
        this.removeItem(slot);
        this.drawn.add(slot);
        this.getInventory().setItem(slot, stack == null ? null : stack.clone());
    }

    @Override
    public boolean onClick(InventoryClickEvent event, HumanEntity player, int clickedSlot, ClickType clickType) {
        ItemTemplate item = this.getItemAtSlot(clickedSlot);
        if (item != null && item.getAction() != null && player instanceof Player clicker) {
            clicker.playSound(clicker, Sound.UI_BUTTON_CLICK, 0.3F, 1.3F);
        }

        return super.onClick(event, player, clickedSlot, clickType);
    }

    /** 关闭这一层：从别的菜单进来的会回到上一层。 */
    protected void backButton(int slot) {
        this.addAction(SlattUi.button(slot, Material.ARROW, "返回", SlattUi.text("回到上一层，没有上一层就关闭", SlattUi.MUTED)), args -> this.close(args.player()));
    }

    @Override
    public void beforeOpening(HumanEntity player) {
        this.viewer = (Player)player;
        this.refresh();
        if (this.ticker == null) {
            this.ticker = Bukkit.getScheduler().runTaskTimer(PlayerDisplay.getPlugin(), () -> {
                if (this.getInventory().getViewers().isEmpty()) {
                    this.ticker.cancel();
                    this.ticker = null;
                } else {
                    this.refresh();
                }
            }, 20L, 20L);
        }
    }
}
