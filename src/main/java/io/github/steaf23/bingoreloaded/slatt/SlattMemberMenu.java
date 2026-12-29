package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/** 名单管理：成员排前面，不在线的也列出来，点头像加入或移出。 */
abstract class SlattMemberMenu extends SlattMenu {
    private static final int PER_PAGE = 45;
    private final String label;
    private int page;

    SlattMemberMenu(MenuBoard board, String label) {
        super(board, label, 6);
        this.label = label;
    }

    protected abstract List<UUID> members();

    /** 名单说明，显示在右下角。 */
    protected abstract Component[] about();

    /** 不在线时 target 为 null，只可能是移出。 */
    protected abstract void toggle(UUID id, @Nullable Player target, Player admin);

    @Override
    protected void draw() {
        List<UUID> members = this.members();
        List<UUID> shown = new ArrayList<>(members);
        Bukkit.getOnlinePlayers()
            .stream()
            .map(p -> (Player)p)
            .filter(p -> !members.contains(p.getUniqueId()))
            .sorted(Comparator.comparing(Player::getName))
            .forEach(p -> shown.add(p.getUniqueId()));
        int pages = Math.max(1, (shown.size() + PER_PAGE - 1) / PER_PAGE);
        this.page = Math.floorMod(this.page, pages);

        for (int i = 0; i < PER_PAGE && this.page * PER_PAGE + i < shown.size(); i++) {
            UUID id = shown.get(this.page * PER_PAGE + i);
            boolean member = members.contains(id);
            Player online = Bukkit.getPlayer(id);
            String name = name(id);
            this.addAction(
                SlattUi.head(
                        i,
                        online,
                        id,
                        name,
                        SlattUi.bold(name, member ? SlattUi.GOLD : SlattUi.TEXT),
                        member ? SlattUi.text("✔ " + this.label, SlattUi.GOOD) : SlattUi.text("不在名单里", SlattUi.MUTED),
                        online == null ? SlattUi.none("不在线") : SlattUi.text("在线", SlattUi.MUTED),
                        SlattUi.hint(member ? "点击移出" : "点击设为" + this.label)
                    )
                    .setGlowing(member),
                args -> {
                    Player target = Bukkit.getPlayer(id);
                    if (target != null || this.members().contains(id)) {
                        this.toggle(id, target, (Player)args.player());
                    }

                    this.refresh();
                }
            );
        }

        if (pages > 1) {
            this.addAction(SlattUi.button(51, Material.SPECTRAL_ARROW, "下一页", SlattUi.field("页码", this.page + 1 + "/" + pages)), args -> {
                this.page++;
                this.refresh();
            });
        }

        this.addItem(SlattUi.button(53, Material.BOOK, this.label + " " + members.size() + " 人", this.about()));
        this.backButton(49);
    }

    static String name(UUID id) {
        OfflinePlayer player = Bukkit.getOfflinePlayer(id);
        return player.getName() == null ? id.toString().substring(0, 8) : player.getName();
    }
}
