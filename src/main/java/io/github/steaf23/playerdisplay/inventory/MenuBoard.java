package io.github.steaf23.playerdisplay.inventory;

import com.github.retrooper.packetevents.PacketEvents;
import io.github.steaf23.playerdisplay.PlayerDisplay;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.Stack;
import java.util.UUID;
import java.util.WeakHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;

public class MenuBoard implements Listener {
    protected final Map<UUID, Stack<Menu>> activeMenus = new HashMap<>();
    /** 打开过的菜单界面。切换菜单的间隙，或者下一个菜单没打开成功时，玩家眼前的界面不在栈顶，里面的东西同样不能动。 */
    private final Set<Inventory> shown = Collections.newSetFromMap(new WeakHashMap<>());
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
            try {
                menu.beforeOpening(player);
            } catch (RuntimeException e) {
                // 没画出来的菜单不能留在栈顶，否则玩家眼前的菜单会失效
                menuStack.remove(menu);
                if (menuStack.isEmpty()) {
                    this.activeMenus.remove(playerId);
                }

                throw e;
            }

            Bukkit.getScheduler().runTask(PlayerDisplay.getPlugin(), task -> {
                this.shown.add(menu.getInventory());
                player.openInventory(menu.getInventory());
            });
        }
    }

    /** 插件停用后没人拦点击，把还开着的菜单都关掉。 */
    public void shutdown() {
        Set<UUID> players = Set.copyOf(this.activeMenus.keySet());
        this.activeMenus.clear();

        for (UUID playerId : players) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) {
                player.closeInventory();
            }
        }
    }

    private boolean isMenu(Inventory inventory, UUID playerId) {
        return this.shown.contains(inventory)
            || this.activeMenus.containsKey(playerId) && this.activeMenus.get(playerId).stream().anyMatch(menu -> menu.getInventory() == inventory);
    }

    /** 菜单开着时，菜单里和自己背包里的东西都不能动。 */
    @EventHandler(priority = EventPriority.LOWEST)
    public void protectClick(InventoryClickEvent event) {
        if (this.isMenu(event.getInventory(), event.getWhoClicked().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void protectDrag(InventoryDragEvent event) {
        if (this.isMenu(event.getInventory(), event.getWhoClicked().getUniqueId())) {
            event.setCancelled(true);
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
