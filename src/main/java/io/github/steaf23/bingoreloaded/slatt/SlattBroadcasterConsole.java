package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class SlattBroadcasterConsole {
    public static final String COMPARE_KEY = "slatt_broadcast_console";
    private static final int SLOT = 8;
    public static final ItemTemplate ITEM = new ItemTemplate(
            8,
            Material.RECOVERY_COMPASS,
            ((TextComponent)Component.text("SLATT·Bingo 直播控制台").color(NamedTextColor.LIGHT_PURPLE)).decorate(TextDecoration.BOLD),
            Component.text("右键打开").color(NamedTextColor.GRAY),
            Component.text("队伍信息 / 快捷传送 / 实时排行").color(NamedTextColor.DARK_GRAY),
            Component.text("物品追踪 / 视角切换").color(NamedTextColor.DARK_GRAY)
        )
        .setCompareKey("slatt_broadcast_console");

    private SlattBroadcasterConsole() {
    }

    public static void giveItem(Player player) {
        revokeItem(player);
        player.getInventory().setItem(8, ITEM.buildItem());
    }

    public static void revokeItem(Player player) {
        ItemStack[] contents = player.getInventory().getContents();

        for (int i = 0; i < contents.length; i++) {
            if (ITEM.isCompareKeyEqual(contents[i])) {
                player.getInventory().setItem(i, null);
            }
        }
    }

    public static void refreshFor(Player player) {
        if (SlattBroadcasters.isBroadcaster(player.getUniqueId())) {
            giveItem(player);
        }
    }
}
