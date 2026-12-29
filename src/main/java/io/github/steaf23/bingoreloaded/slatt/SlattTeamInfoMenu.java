package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.playerdisplay.inventory.BasicMenu;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;

public class SlattTeamInfoMenu extends BasicMenu {
    private final BingoSession session;

    public SlattTeamInfoMenu(MenuBoard menuBoard, BingoSession session) {
        super(menuBoard, Component.text("队伍信息与快捷传送"), 6);
        this.session = session;
        this.build();
    }

    private void build() {
        List<BingoTeam> teams = new ArrayList<>();
        this.session.teamManager.getActiveTeams().getTeams().forEach(teams::add);
        int row = 0;

        for (BingoTeam team : teams) {
            if (row >= 5) {
                break;
            }

            SlattScoring scoring = this.session.getScoring();
            int points = scoring != null ? scoring.getPoints(team) : team.getCompleteCount();
            this.addItem(
                new ItemTemplate(
                    0,
                    row,
                    Material.WHITE_BANNER,
                    team.getColoredName().decorate(TextDecoration.BOLD),
                    Component.text("成员 " + team.getMembers().size() + " 人").color(NamedTextColor.GRAY),
                    Component.text("当前 " + points + " 分").color(NamedTextColor.GOLD)
                )
            );
            int col = 1;
            Iterator var8 = team.getMembers().iterator();

            while (true) {
                if (var8.hasNext()) {
                    BingoParticipant member = (BingoParticipant)var8.next();
                    if (col < 9) {
                        this.addMemberEntry(col, row, team, member);
                        col++;
                        continue;
                    }
                }

                row++;
                break;
            }
        }

        if (teams.isEmpty()) {
            this.addItem(new ItemTemplate(22, Material.BARRIER, Component.text("当前没有队伍").color(NamedTextColor.RED)));
        }

        this.addAction(
            new ItemTemplate(49, Material.ARROW, Component.text("返回控制台").color(NamedTextColor.GRAY)),
            args -> new SlattConsoleMenu(this.getMenuBoard(), this.session).open(args.player())
        );
    }

    private void addMemberEntry(int col, int row, BingoTeam team, BingoParticipant member) {
        Player online = member.sessionPlayer().orElse(null);
        String name = member.getName();
        if (online == null) {
            this.addItem(
                new ItemTemplate(
                    col,
                    row,
                    Material.GRAY_DYE,
                    Component.text(name).color(NamedTextColor.DARK_GRAY),
                    team.getColoredName(),
                    Component.text("离线，无法传送").color(NamedTextColor.DARK_GRAY)
                )
            );
        } else {
            this.addAction(
                new ItemTemplate(
                    col,
                    row,
                    Material.PLAYER_HEAD,
                    Component.text(name).color(NamedTextColor.WHITE),
                    team.getColoredName(),
                    Component.text("点击传送到该玩家").color(NamedTextColor.GRAY)
                ),
                args -> {
                    if (args.player() instanceof Player viewer) {
                        viewer.teleport(online);
                        viewer.sendMessage(
                            ((TextComponent)((TextComponent)((TextComponent)((TextComponent)Component.text("已传送到 ").color(NamedTextColor.GRAY))
                                            .append(Component.text(name).color(NamedTextColor.WHITE)))
                                        .append(Component.text(" (").color(NamedTextColor.GRAY)))
                                    .append(team.getColoredName()))
                                .append(Component.text(")").color(NamedTextColor.GRAY))
                        );
                        this.close(viewer);
                    }
                }
            );
        }
    }
}
