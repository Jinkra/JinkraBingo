package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.playerdisplay.inventory.BasicMenu;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

public class SlattBroadcasterMenu extends BasicMenu {
    @Nullable
    private final BingoSession session;

    public SlattBroadcasterMenu(MenuBoard menuBoard, @Nullable BingoSession session) {
        super(menuBoard, Component.text("直播成员管理"), 6);
        this.session = session;
        this.refresh();
    }

    private void refresh() {
        List<Player> online = new ArrayList<>(Bukkit.getOnlinePlayers());
        int slot = 0;

        for (Player player : online) {
            if (slot >= 45) {
                break;
            }

            this.addAction(this.buildEntry(slot, player), args -> {
                if (args.player() instanceof Player admin) {
                    this.toggle(player, admin);
                    this.refresh();
                }
            });
            slot++;
        }

        this.addItem(
            new ItemTemplate(
                49,
                Material.PAPER,
                Component.text("当前直播成员: " + SlattBroadcasters.count() + " 人").color(NamedTextColor.LIGHT_PURPLE),
                Component.text("点击玩家头像切换其身份").color(NamedTextColor.GRAY),
                Component.text("直播成员不参与比赛，只旁观").color(NamedTextColor.DARK_GRAY)
            )
        );
    }

    private ItemTemplate buildEntry(int slot, Player player) {
        boolean isBroadcaster = SlattBroadcasters.isBroadcaster(player.getUniqueId());
        ItemTemplate item = new ItemTemplate(
            slot,
            isBroadcaster ? Material.LIME_DYE : Material.GRAY_DYE,
            Component.text(player.getName()).color(isBroadcaster ? NamedTextColor.LIGHT_PURPLE : NamedTextColor.WHITE),
            isBroadcaster ? Component.text("✔ 直播成员").color(NamedTextColor.LIGHT_PURPLE) : Component.text("普通玩家").color(NamedTextColor.GRAY),
            Component.text("点击切换").color(NamedTextColor.DARK_GRAY)
        );
        return isBroadcaster ? item.setGlowing(true) : item;
    }

    private void toggle(Player target, Player admin) {
        UUID id = target.getUniqueId();
        if (SlattBroadcasters.isBroadcaster(id)) {
            SlattBroadcasters.remove(id);
            target.sendMessage(Component.text("你已离开直播成员组。").color(NamedTextColor.GRAY));
            SlattBroadcasterConsole.revokeItem(target);
            admin.sendMessage(Component.text(target.getName() + " 已从直播成员组移除。").color(NamedTextColor.GRAY));
        } else {
            SlattBroadcasters.add(id);
            target.sendMessage(
                Component.text().append(((TextComponent)Component.text("您已加入直播成员组").color(NamedTextColor.LIGHT_PURPLE)).decorate(TextDecoration.BOLD)).build()
            );
            target.sendMessage(Component.text("物品栏已获得 SLATT·Bingo 直播控制台。").color(NamedTextColor.GRAY));
            SlattBroadcasterConsole.giveItem(target);
            if (this.session != null) {
                BingoParticipant participant = this.session.teamManager.getPlayerAsParticipant(target);
                if (participant != null) {
                    this.session.removeParticipant(participant);
                    target.getInventory().clear();
                    target.setGameMode(GameMode.SPECTATOR);
                    SlattBroadcasterConsole.giveItem(target);
                }
            }

            admin.sendMessage(Component.text(target.getName() + " 已加入直播成员组。").color(NamedTextColor.LIGHT_PURPLE));
        }
    }
}
