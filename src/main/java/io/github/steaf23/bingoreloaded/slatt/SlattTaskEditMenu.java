package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.gameloop.phase.BingoGame;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.settings.BingoGamemode;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;

/** 裁判改一支队伍的任务完成情况，封锁、轮换、完全模式用。 */
public class SlattTaskEditMenu extends SlattMenu {
    private final BingoSession session;
    private final BingoTeam team;

    public SlattTaskEditMenu(MenuBoard board, BingoSession session, BingoTeam team) {
        super(board, "修改任务", 6);
        this.session = session;
        this.team = team;
    }

    @Override
    protected void draw() {
        this.backButton(49);
        BingoGame game = SlattStandings.game(this.session);
        if (game == null || this.team.getCard().isEmpty()) {
            this.addItem(SlattUi.button(22, Material.CLOCK, "本局已经结束", SlattUi.text("不能再修改", SlattUi.MUTED)));
            return;
        }

        List<GameTask> tasks = this.team.getCard().get().getTasks();
        int n = SlattStandings.settings(this.session).size().size;
        int left = n == 5 ? 2 : 3;
        boolean undo = game.getSettings().mode() != BingoGamemode.HOTSWAP;
        this.addItem(new ItemTemplate(0, SlattUi.dyed(this.team.getColor(), "BANNER"), this.team.getColoredName(), SlattUi.field("已完成", this.team.getCompleteCount() + " 项")));

        for (int i = 0; i < Math.min(tasks.size(), n * n); i++) {
            GameTask task = tasks.get(i);
            BingoTeam owner = task.getCompletedTeam().orElse(null);
            int x = left + i % n;
            int y = i / n;
            Component name = task.data.getName().color(SlattUi.TEXT);
            if (task.isVoided()) {
                this.addItem(new ItemTemplate(x, y, Material.STRUCTURE_VOID, name, SlattUi.none("已作废")));
            } else if (owner == null) {
                this.addAction(new ItemTemplate(x, y, task.material, name, SlattUi.text("还没完成", SlattUi.MUTED), SlattUi.hint("点击判这队完成")), args -> {
                    game.judgeComplete(task, this.team);
                    this.refresh();
                });
            } else if (owner.equals(this.team) && undo) {
                ItemTemplate item = new ItemTemplate(
                    x,
                    y,
                    SlattUi.dyed(owner.getColor(), "STAINED_GLASS_PANE"),
                    name,
                    SlattUi.text("✔ 这队已完成", SlattUi.GOOD),
                    SlattUi.text("撤销后，身上还有这个物品的话会马上重新算完成", SlattUi.MUTED),
                    SlattUi.hint("按住 Shift 点击，撤销完成")
                );
                this.addAction(item.setGlowing(true), args -> {
                    if (args.clickType().isShiftClick()) {
                        game.judgeUndo(task, this.team);
                        this.refresh();
                    }
                });
            } else {
                this.addItem(new ItemTemplate(x, y, SlattUi.dyed(owner.getColor(), "STAINED_GLASS_PANE"), name, SlattUi.field("完成", SlattUi.teamName(owner))));
            }
        }
    }
}
