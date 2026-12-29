package io.github.steaf23.playerdisplay.inventory;

import com.github.retrooper.packetevents.PacketEvents;
import io.github.steaf23.playerdisplay.PlayerDisplay;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.Stack;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class MenuBoard implements Listener {
    protected final Map<UUID, Stack<Menu>> activeMenus = new HashMap<>();
    private final MenuPacketListener packetListener = new MenuPacketListener(this.activeMenus);
    private static final Set<ClickType> CLICK_TYPES_TO_IGNORE = Set.of(
        ClickType.DOUBLE_CLICK, ClickType.DROP, ClickType.CREATIVE, ClickType.CONTROL_DROP, ClickType.SWAP_OFFHAND
    );

    public MenuBoard() {
        PacketEvents.getAPI().getEventManager().registerListener(this.packetListener);
    }

    public void close(Menu menu, HumanEntity player) {
        UUID playerId = player.getUniqueId();
        if (this.activeMenus.containsKey(playerId)) {
            Stack<Menu> menus = this.activeMenus.get(playerId);
            if (menus.peek() == menu) {
                Menu menuToClose = menus.pop();
                menuToClose.beforeClosing(player);
                if (menus.isEmpty()) {
                    this.activeMenus.remove(playerId);
                    Bukkit.getScheduler().runTask(PlayerDisplay.getPlugin(), task -> player.closeInventory());
                } else {
                    this.open(this.activeMenus.get(playerId).peek(), player);
                }
            }
        }
    }

    public void closeAll(HumanEntity player) {
        UUID playerId = player.getUniqueId();
        if (this.activeMenus.containsKey(playerId)) {
            Stack<Menu> menus = this.activeMenus.get(playerId);

            while (!this.activeMenus.get(playerId).isEmpty()) {
                menus.pop().beforeClosing(player);
            }

            this.activeMenus.remove(playerId);
            player.closeInventory();
        }
    }

    public void open(Menu menu, HumanEntity player) {
        UUID playerId = player.getUniqueId();
        if (!this.activeMenus.containsKey(playerId)) {
            this.activeMenus.put(playerId, new Stack<>());
        }

        Stack<Menu> menuStack = this.activeMenus.get(playerId);
        if (!menuStack.isEmpty() && menuStack.peek().openOnce()) {
            menuStack.pop().beforeClosing(player);
        }

        if (!menuStack.contains(menu)) {
            menuStack.push(menu);
        }

        if (menuStack.peek() == menu) {
            menu.beforeOpening(player);
            Bukkit.getScheduler().runTask(PlayerDisplay.getPlugin(), task -> player.openInventory(menu.getInventory()));
        }
    }

    @EventHandler
    public void handleInventoryClick(InventoryClickEvent event) {
        UUID playerId = event.getWhoClicked().getUniqueId();
        if (this.activeMenus.containsKey(playerId)) {
            Menu menu = this.activeMenus.get(playerId).peek();
            if (menu.getInventory() == event.getInventory()) {
                event.setCancelled(true);
                if (!CLICK_TYPES_TO_IGNORE.contains(event.getClick())) {
                    if (event.getInventory().getSize() >= event.getRawSlot()
                        && event.getRawSlot() >= 0
                        && event.getCurrentItem() != null
                        && event.getCurrentItem().getType() != Material.AIR) {
                        boolean cancel = menu.onClick(event, event.getWhoClicked(), event.getRawSlot(), event.getClick());
                        event.setCancelled(cancel);
                    }
                }
            }
        }
    }

    @EventHandler
    public void handleInventoryDrag(InventoryDragEvent event) {
        UUID playerId = event.getWhoClicked().getUniqueId();
        if (this.activeMenus.containsKey(playerId)) {
            Menu menu = this.activeMenus.get(playerId).peek();
            if (menu.getInventory() == event.getInventory()) {
                boolean cancel = menu.onDrag(event);
                event.setCancelled(cancel);
            }
        }
    }

    @EventHandler
    public void handleInventoryClose(InventoryCloseEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        if (this.activeMenus.containsKey(playerId)) {
            Menu topMenu = this.activeMenus.get(playerId).peek();
            if (topMenu.getInventory() == event.getInventory()) {
                this.close(topMenu, event.getPlayer());
            }
        }
    }

    @EventHandler
    public void handlePlayerQuit(PlayerQuitEvent event) {
        if (this.activeMenus.containsKey(event.getPlayer().getUniqueId())) {
            this.closeAll(event.getPlayer());
        }
    }
}
