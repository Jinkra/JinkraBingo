package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.gameloop.phase.BingoGame;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** 分数与任务：每队一行。比分模式直接改分，其他模式点旗帜去改任务。 */
public class SlattScoreMenu extends SlattMenu {
    private static final int[] STEPS = {-5, -1, 1, 5};
    private final BingoSession session;

    public SlattScoreMenu(MenuBoard board, BingoSession session) {
        super(board, "分数与任务", 6);
        this.session = session;
    }

    @Override
    protected void draw() {
        this.backButton(49);
        BingoGame game = SlattStandings.game(this.session);
        if (game == null) {
            this.addItem(SlattUi.button(22, Material.CLOCK, "现在没有对局", SlattUi.text("开局后可以在这里调整", SlattUi.MUTED)));
            return;
        }

        boolean points = this.session.getScoring() != null;
        List<BingoTeam> teams = SlattStandings.ranked(this.session)
            .stream()
            .sorted(java.util.Comparator.comparingInt(t -> SlattTeams.indexOf(t.getIdentifier())))
            .toList();

        for (int row = 0; row < Math.min(5, teams.size()); row++) {
            BingoTeam team = teams.get(row);
            int score = SlattStandings.score(this.session, team);
            ItemTemplate banner = new ItemTemplate(
                1,
                row,
                SlattUi.dyed(team.getColor(), "BANNER"),
                team.getColoredName(),
                SlattUi.field("得分", SlattStandings.scoreText(this.session, team)),
                SlattUi.field("任务", SlattStandings.activeTasks(this.session, team) + " / " + SlattStandings.totalTasks(this.session)),
                SlattUi.hint(points ? "点击查看这队的卡片" : "点击修改任务")
            );
            this.addAction(banner.setAmount(Math.max(1, score)), args -> {
                if (points) {
                    team.getCard().ifPresent(card -> card.showInventory((Player)args.player()));
                } else {
                    new SlattTaskEditMenu(this.getMenuBoard(), this.session, team).open(args.player());
                }
            });
            if (points) {
                for (int i = 0; i < STEPS.length; i++) {
                    this.addStep(game, team, row, i, score);
                }
            }
        }
    }

    private void addStep(BingoGame game, BingoTeam team, int row, int index, int score) {
        int step = STEPS[index];
        int goal = this.session.getScoring().getWinScore();
        Component note = score + step >= goal ? SlattUi.text("会达到目标分，直接获胜", SlattUi.BAD) : SlattUi.text("公屏会通知所有人", SlattUi.MUTED);
        ItemTemplate item = new ItemTemplate(
            3 + index + (index > 1 ? 1 : 0),
            row,
            step > 0 ? Material.LIME_DYE : Material.RED_DYE,
            SlattUi.bold((step > 0 ? "+" : "") + step + " 分", step > 0 ? SlattUi.GOOD : SlattUi.BAD),
            SlattUi.teamName(team),
            note
        );
        this.addAction(item.setAmount(Math.abs(step)), args -> {
            game.adjustScore(team, step);
            this.refresh();
        });
    }
}
