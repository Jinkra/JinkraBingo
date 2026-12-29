package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;

/** 实时排行：每队一行，中间六格是进度条。 */
public class SlattRankingMenu extends SlattMenu {
    private static final int BAR_CELLS = 6;
    private final BingoSession session;

    public SlattRankingMenu(MenuBoard menuBoard, BingoSession session) {
        super(menuBoard, "实时排行", 6);
        this.session = session;
    }

    @Override
    protected void draw() {
        this.backButton(49);
        if (SlattStandings.game(this.session) == null) {
            this.addItem(SlattUi.button(22, Material.CLOCK, "对局还没开始", SlattUi.text("开局后这里会显示实时名次", SlattUi.MUTED)));
            return;
        }

        int goal = SlattStandings.goal(this.session);
        this.addItem(SlattUi.button(4, Material.GOLDEN_HELMET, "实时排行", SlattUi.field("目标", SlattRules.goal(SlattStandings.settings(this.session)))));
        List<BingoTeam> ranked = SlattStandings.ranked(this.session);

        for (int row = 1; row <= Math.min(4, ranked.size()); row++) {
            BingoTeam team = ranked.get(row - 1);
            int score = SlattStandings.score(this.session, team);
            int rank = SlattStandings.rank(this.session, ranked, team);
            Component[] lore = this.details(team);
            Component name = Component.empty().append(SlattUi.bold("第 " + rank + " 名  ", SlattUi.rankColor(rank))).append(team.getColoredName());
            this.addItem(new ItemTemplate(0, row, SlattUi.rankIcon(rank), name, lore));
            this.addItem(new ItemTemplate(1, row, SlattUi.dyed(team.getColor(), "BANNER"), team.getColoredName(), lore));
            int filled = goal <= 0 ? 0 : Math.clamp(Math.round((float)score * BAR_CELLS / goal), score > 0 ? 1 : 0, BAR_CELLS);

            for (int cell = 0; cell < BAR_CELLS; cell++) {
                Material pane = cell < filled ? SlattUi.dyed(team.getColor(), "STAINED_GLASS_PANE") : Material.LIGHT_GRAY_STAINED_GLASS_PANE;
                this.addItem(new ItemTemplate(2 + cell, row, pane, name, lore));
            }

            this.addItem(new ItemTemplate(8, row, Material.NETHER_STAR, SlattStandings.scoreText(this.session, team), lore).setAmount(Math.clamp(score, 1, 64)));
        }
    }

    private Component[] details(BingoTeam team) {
        List<Component> lore = new ArrayList<>();
        lore.add(SlattUi.field("得分", SlattStandings.scoreText(this.session, team)));
        lore.add(SlattUi.field("任务", SlattStandings.activeTasks(this.session, team) + " / " + SlattStandings.totalTasks(this.session)));
        SlattScoring scoring = this.session.getScoring();
        if (scoring != null) {
            lore.add(SlattUi.field("连线", scoring.getLineCount(team) + " 条"));
        }

        lore.add(Component.empty());
        team.getMembers()
            .stream()
            .sorted(Comparator.comparingInt(BingoParticipant::getAmountOfTaskCompleted).reversed().thenComparing(BingoParticipant::getName))
            .forEach(member -> lore.add(SlattUi.text(member.getName(), SlattUi.TEXT).append(SlattUi.text("  完成 " + member.getAmountOfTaskCompleted(), SlattUi.MUTED))));
        return lore.toArray(Component[]::new);
    }
}
