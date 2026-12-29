package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class SlattBroadcasterConsole {
    public static final String COMPARE_KEY = "slatt_broadcast_console";
    private static final int SLOT = 8;
    public static final ItemTemplate ITEM = new ItemTemplate(
            SLOT,
            Material.RECOVERY_COMPASS,
            SlattUi.brand("直播控制台"),
            SlattUi.text("跟拍选手、实时排行、物品追踪", SlattUi.MUTED),
            SlattUi.text("旁观模式下请用 /bingo console", SlattUi.MUTED),
            SlattUi.hint("右键打开")
        )
        .setCompareKey(COMPARE_KEY);

    private SlattBroadcasterConsole() {
    }

    public static void giveItem(Player player) {
        revokeItem(player);
        ItemStack existing = player.getInventory().getItem(SLOT);
        player.getInventory().setItem(SLOT, ITEM.buildItem());
        if (existing != null && !existing.getType().isAir()) {
            player.getInventory().addItem(existing).values().forEach(rest -> player.getWorld().dropItem(player.getLocation(), rest));
        }
    }

    public static void revokeItem(Player player) {
        ItemStack[] contents = player.getInventory().getContents();

        for (int i = 0; i < contents.length; i++) {
            if (ITEM.isCompareKeyEqual(contents[i])) {
                player.getInventory().setItem(i, null);
            }
        }
    }

    /** 旁观模式下点不了手里的物品，给一个能点的链接。 */
    public static void sendOpenHint(Player player) {
        player.sendMessage(
            SlattUi.bold("[点这里打开直播控制台]", SlattUi.GOLD)
                .clickEvent(ClickEvent.runCommand("/bingo console"))
                .hoverEvent(HoverEvent.showText(SlattUi.text("/bingo console", SlattUi.TEXT)))
        );
    }

    public static void refreshFor(Player player) {
        if (SlattBroadcasters.isBroadcaster(player.getUniqueId())) {
            giveItem(player);
            if (player.getGameMode() == GameMode.SPECTATOR) {
                sendOpenHint(player);
            }
        }
    }
}
