package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.entity.Allay;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

/** 任务卡、规则卡和各种功能物品只能待在自己背包里：不能丢、不能放进容器、不会掉落。 */
public final class SlattLockedItems implements Listener {
    private static final Set<String> KEYS = Set.of("card", SlattRules.COMPARE_KEY, "team", "vote", SlattBroadcasterConsole.COMPARE_KEY);

    public static boolean isLocked(ItemStack stack) {
        return stack != null && !stack.getType().isAir() && KEYS.stream().anyMatch(key -> ItemTemplate.isCompareKeyEqual(stack, key));
    }

    private static boolean isBundle(ItemStack stack) {
        return stack != null && stack.getType().name().endsWith("BUNDLE");
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onDrop(PlayerDropItemEvent event) {
        if (isLocked(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onDeath(PlayerDeathEvent event) {
        event.getDrops().removeIf(SlattLockedItems::isLocked);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onClick(InventoryClickEvent event) {
        ItemStack cursor = event.getCursor();
        ItemStack current = event.getCurrentItem();
        // 收纳袋会把点到的物品装进去
        if (isLocked(cursor) && isBundle(current) || isLocked(current) && isBundle(cursor)) {
            event.setCancelled(true);
            return;
        }

        if (event.getRawSlot() >= 0 && event.getRawSlot() < event.getView().getTopInventory().getSize()) {
            ItemStack swapped = null;
            if (event.getClick() == ClickType.NUMBER_KEY) {
                swapped = event.getWhoClicked().getInventory().getItem(event.getHotbarButton());
            } else if (event.getClick() == ClickType.SWAP_OFFHAND) {
                swapped = event.getWhoClicked().getInventory().getItemInOffHand();
            }

            if (isLocked(cursor) || isLocked(swapped)) {
                event.setCancelled(true);
            }
        } else if (event.isShiftClick() && isLocked(current) && event.getView().getType() != InventoryType.CRAFTING) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onDrag(InventoryDragEvent event) {
        int top = event.getView().getTopInventory().getSize();
        if (isLocked(event.getOldCursor()) && event.getRawSlots().stream().anyMatch(slot -> slot < top)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        if ((event.getRightClicked() instanceof ItemFrame || event.getRightClicked() instanceof Allay)
            && isLocked(event.getPlayer().getInventory().getItem(event.getHand()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onArmorStand(PlayerArmorStandManipulateEvent event) {
        if (isLocked(event.getPlayerItem())) {
            event.setCancelled(true);
        }
    }

    /** 讲台、雕纹书架、饰纹陶罐会收走手里的东西；规则卡右键直接打开。 */
    @EventHandler(priority = EventPriority.LOW)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK || !isLocked(event.getItem())) {
            return;
        }

        if (SlattRules.isRules(event.getItem())) {
            event.setCancelled(true);
            Player player = event.getPlayer();
            player.openBook(event.getItem());
        } else if (event.getClickedBlock() != null) {
            Material block = event.getClickedBlock().getType();
            if (block == Material.DECORATED_POT || block == Material.CHISELED_BOOKSHELF || block == Material.LECTERN) {
                event.setCancelled(true);
            }
        }
    }
}
