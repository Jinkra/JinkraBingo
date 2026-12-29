package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.bingoreloaded.cards.TaskCard;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import io.github.steaf23.bingoreloaded.tasks.data.ItemTask;
import io.github.steaf23.playerdisplay.util.PDCHelper;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.InventoryType.SlotType;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/** 每秒核对各队身上的任务物品，每局一个实例。 */
public final class SlattItemWatcher {
    /** 掉线这么久之内，身上的物品仍算在队伍里，免得网络一抖就扣分。 */
    public static final long OFFLINE_GRACE_MILLIS = 60_000L;
    /** 关掉界面时物品会还给玩家的界面，里面的物品算还在身上。 */
    private static final Set<InventoryType> RETURNING = EnumSet.of(
        InventoryType.CRAFTING,
        InventoryType.WORKBENCH,
        InventoryType.ANVIL,
        InventoryType.GRINDSTONE,
        InventoryType.SMITHING,
        InventoryType.LOOM,
        InventoryType.CARTOGRAPHY,
        InventoryType.STONECUTTER,
        InventoryType.ENCHANTING
    );
    private final Map<UUID, Seen> lastSeen = new HashMap<>();

    private record Seen(Set<Material> materials, long time) {
    }

    /** 玩家身上的全部物品：背包、装备、鼠标上拿着的、合成格等界面里还没收回的。 */
    public static List<ItemStack> carriedItems(Player player) {
        List<ItemStack> items = new ArrayList<>();

        for (ItemStack stack : player.getInventory().getContents()) {
            add(items, stack);
        }

        add(items, player.getItemOnCursor());
        InventoryView view = player.getOpenInventory();
        if (RETURNING.contains(view.getType())) {
            for (int slot = 0; slot < view.getTopInventory().getSize(); slot++) {
                if (view.getSlotType(slot) != SlotType.RESULT) {
                    add(items, view.getTopInventory().getItem(slot));
                }
            }
        }

        return items;
    }

    private static void add(List<ItemStack> items, ItemStack stack) {
        if (stack != null && !stack.getType().isAir()) {
            items.add(stack);
        }
    }

    /** 开局和复活时发的套件物品、任务卡和规则卡，不能拿来完成任务。 */
    public static boolean isKitItem(ItemStack stack) {
        return stack != null
            && stack.hasItemMeta()
            && (SlattLockedItems.isLocked(stack) || stack.getItemMeta().getPersistentDataContainer().has(PDCHelper.createKey("kit.kit_item"), PersistentDataType.BOOLEAN));
    }

    /** 比赛暂停过，掉线宽限也顺延。 */
    public void extendGrace(long millis) {
        this.lastSeen.replaceAll((id, seen) -> new Seen(seen.materials(), seen.time() + millis));
    }

    /** 更新得分，返回刚刚丢失的物品。 */
    public Set<Material> syncTeam(BingoTeam team, SlattScoring scoring, long gameTime) {
        TaskCard card = team.getCard().orElse(null);
        if (card == null) {
            return Set.of();
        }

        Set<Material> required = new HashSet<>();

        for (GameTask task : card.getTasks()) {
            if (task.type == GameTask.TaskType.ITEM && task.isCompletedBy(team)) {
                required.add(((ItemTask)task.data).material());
            }
        }

        long now = System.currentTimeMillis();
        Set<Material> present = new HashSet<>();

        for (BingoParticipant member : List.copyOf(team.getMembers())) {
            Player player = member.sessionPlayer().orElse(null);
            if (player != null) {
                Set<Material> carried = new HashSet<>();

                for (ItemStack stack : carriedItems(player)) {
                    if (required.contains(stack.getType()) && !isKitItem(stack)) {
                        carried.add(stack.getType());
                    }
                }

                this.lastSeen.put(member.getId(), new Seen(carried, now));
                present.addAll(carried);
            } else {
                Seen seen = this.lastSeen.get(member.getId());
                if (seen != null && now - seen.time() < OFFLINE_GRACE_MILLIS) {
                    present.addAll(seen.materials());
                }
            }
        }

        Set<Material> lost = new HashSet<>();

        for (Material material : required) {
            if (present.contains(material)) {
                scoring.gainItem(team, material);
            } else if (scoring.loseItem(team, material, gameTime)) {
                lost.add(material);
            }
        }

        return lost;
    }
}
