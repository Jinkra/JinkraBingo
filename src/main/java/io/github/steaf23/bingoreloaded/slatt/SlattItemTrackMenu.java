package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.bingoreloaded.cards.TaskCard;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import io.github.steaf23.bingoreloaded.tasks.data.ItemTask;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** 物品追踪：各队同卡时按卡片的样子排列，发光的表示有人拿着。 */
public class SlattItemTrackMenu extends SlattMenu {
    private final BingoSession session;

    public SlattItemTrackMenu(MenuBoard menuBoard, BingoSession session) {
        super(menuBoard, "物品追踪", 6);
        this.session = session;
    }

    @Override
    protected void draw() {
        this.backButton(49);
        List<Material> materials = new ArrayList<>(this.collectTaskMaterials());
        if (materials.isEmpty()) {
            this.addItem(SlattUi.button(22, Material.CLOCK, "没有物品任务", SlattUi.text("开局后会列出卡片上的物品", SlattUi.MUTED)));
            return;
        }

        boolean asCard = materials.size() == 25;

        for (int i = 0; i < Math.min(45, materials.size()); i++) {
            this.addEntry(asCard ? i / 5 * 9 + 2 + i % 5 : i, materials.get(i));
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

    private void addEntry(int slot, Material material) {
        List<Component> lore = new ArrayList<>();
        UUID holder = null;

        for (BingoTeam team : SlattStandings.ranked(this.session)) {
            for (BingoParticipant member : team.getMembers()) {
                Player player = member.sessionPlayer().orElse(null);
                int amount = player == null ? 0 : count(player, material);
                if (amount > 0) {
                    holder = holder == null ? player.getUniqueId() : holder;
                    lore.add(
                        Component.empty()
                            .append(SlattUi.mark(team.getColor()))
                            .append(SlattUi.text(member.getName(), SlattUi.TEXT))
                            .append(SlattUi.text("  ×" + amount, SlattUi.MUTED))
                    );
                }
            }
        }

        boolean held = holder != null;
        lore.add(held ? SlattUi.hint("点击传送到第一位持有者") : SlattUi.none("还没有人拿着"));
        ItemTemplate item = new ItemTemplate(
                slot, material, Component.translatable(material.translationKey()).color(held ? SlattUi.GOLD : SlattUi.MUTED), lore.toArray(Component[]::new)
            )
            .setGlowing(held);
        UUID target = holder;
        this.addAction(item, args -> {
            if (target != null) {
                Player player = (Player)args.player();
                this.getMenuBoard().closeAll(player);
                SlattCamera.follow(player, target, false);
            }
        });
    }

    private static int count(Player player, Material material) {
        return SlattItemWatcher.carriedItems(player)
            .stream()
            .filter(stack -> stack.getType() == material && !SlattItemWatcher.isKitItem(stack))
            .mapToInt(ItemStack::getAmount)
            .sum();
    }
}
