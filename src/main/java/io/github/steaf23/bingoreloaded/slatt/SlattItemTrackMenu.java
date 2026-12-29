package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.bingoreloaded.cards.TaskCard;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import io.github.steaf23.bingoreloaded.tasks.data.ItemTask;
import io.github.steaf23.playerdisplay.inventory.BasicMenu;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class SlattItemTrackMenu extends BasicMenu {
    private final BingoSession session;

    public SlattItemTrackMenu(MenuBoard menuBoard, BingoSession session) {
        super(menuBoard, Component.text("任务物品追踪"), 6);
        this.session = session;
        this.build();
    }

    private void build() {
        Set<Material> materials = this.collectTaskMaterials();
        if (materials.isEmpty()) {
            this.addItem(
                new ItemTemplate(
                    22, Material.BARRIER, Component.text("当前没有物品任务").color(NamedTextColor.RED), Component.text("对局未开始或卡片无物品任务").color(NamedTextColor.GRAY)
                )
            );
            this.addBackButton();
        } else {
            int slot = 0;

            for (Material material : materials) {
                if (slot >= 45) {
                    break;
                }

                this.addItem(this.buildEntry(slot, material));
                slot++;
            }

            this.addBackButton();
        }
    }

    private Set<Material> collectTaskMaterials() {
        Set<Material> materials = new LinkedHashSet<>();

        for (BingoTeam team : this.session.teamManager.getActiveTeams().getTeams()) {
            TaskCard card = team.getCard().orElse(null);
            if (card != null) {
                for (GameTask task : card.getTasks()) {
                    if (task.type == GameTask.TaskType.ITEM) {
                        materials.add(((ItemTask)task.data).material());
                    }
                }
            }
        }

        return materials;
    }

    private ItemTemplate buildEntry(int slot, Material material) {
        List<Component> holders = new ArrayList<>();

        for (BingoTeam team : this.session.teamManager.getActiveTeams().getTeams()) {
            for (BingoParticipant member : team.getMembers()) {
                Player player = member.sessionPlayer().orElse(null);
                if (player != null) {
                    int amount = this.countInInventory(player, material);
                    if (amount > 0) {
                        holders.add(
                            ((TextComponent)Component.text(" - " + member.getName() + " ×" + amount + "  ").color(NamedTextColor.WHITE))
                                .append(team.getColoredName())
                        );
                    }
                }
            }
        }

        List<Component> lore = new ArrayList<>();
        if (holders.isEmpty()) {
            lore.add(Component.text("没有任何玩家持有").color(NamedTextColor.DARK_GRAY));
        } else {
            lore.add(Component.text("持有者:").color(NamedTextColor.GRAY));
            lore.addAll(holders);
        }

        return new ItemTemplate(slot, material, Component.translatable(material.translationKey()).color(NamedTextColor.YELLOW), lore.toArray(new Component[0]));
    }

    private int countInInventory(Player player, Material material) {
        int total = 0;

        for (ItemStack stack : player.getInventory().getContents()) {
            if (stack != null && stack.getType() == material) {
                total += stack.getAmount();
            }
        }

        return total;
    }

    private void addBackButton() {
        this.addAction(
            new ItemTemplate(49, Material.ARROW, Component.text("返回控制台").color(NamedTextColor.GRAY)),
            args -> new SlattConsoleMenu(this.getMenuBoard(), this.session).open(args.player())
        );
    }
}
