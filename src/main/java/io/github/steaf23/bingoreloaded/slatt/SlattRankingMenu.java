package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.playerdisplay.inventory.BasicMenu;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;

public class SlattRankingMenu extends BasicMenu {
    private static final Material[] MEDALS = new Material[]{Material.GOLD_INGOT, Material.IRON_INGOT, Material.COPPER_INGOT, Material.COAL};
    private final BingoSession session;

    public SlattRankingMenu(MenuBoard menuBoard, BingoSession session) {
        super(menuBoard, Component.text("实时排行"), 4);
        this.session = session;
        this.build();
    }

    private void build() {
        SlattScoring scoring = this.session.getScoring();
        List<BingoTeam> teams = new ArrayList<>();
        this.session.teamManager.getActiveTeams().getTeams().forEach(teams::add);
        if (scoring == null) {
            this.addItem(
                new ItemTemplate(
                    13, Material.BARRIER, Component.text("当前对局未启用积分制").color(NamedTextColor.RED), Component.text("积分制只在普通模式下生效").color(NamedTextColor.GRAY)
                )
            );
            this.addBackButton();
        } else {
            List<BingoTeam> ranked = scoring.sortedByPoints(teams);
            int slot = 10;
            int rank = 1;

            for (BingoTeam team : ranked) {
                if (rank > 4) {
                    break;
                }

                List<Component> lore = new ArrayList<>();
                lore.add(((TextComponent)Component.text(scoring.getPoints(team) + " 分").color(NamedTextColor.GOLD)).decorate(TextDecoration.BOLD));
                lore.add(Component.text("目标 " + scoring.getWinScore() + " 分").color(NamedTextColor.DARK_GRAY));

                for (BingoParticipant member : team.getMembers()) {
                    lore.add(Component.text(" - " + member.getName()).color(NamedTextColor.GRAY));
                }

                this.addItem(
                    new ItemTemplate(
                        slot,
                        MEDALS[Math.min(rank - 1, MEDALS.length - 1)],
                        ((TextComponent)Component.text("第 " + rank + " 名  ").color(NamedTextColor.YELLOW))
                            .append(team.getColoredName().decorate(TextDecoration.BOLD)),
                        lore.toArray(new Component[0])
                    )
                );
                slot++;
                rank++;
            }

            this.addBackButton();
        }
    }

    private void addBackButton() {
        this.addAction(
            new ItemTemplate(31, Material.ARROW, Component.text("返回控制台").color(NamedTextColor.GRAY)),
            args -> new SlattConsoleMenu(this.getMenuBoard(), this.session).open(args.player())
        );
    }
}
