package io.github.steaf23.bingoreloaded.gui.inventory.card;

import org.bukkit.entity.Player;
import io.github.steaf23.bingoreloaded.slatt.SlattRules;
import io.github.steaf23.bingoreloaded.cards.CardSize;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.gameloop.phase.BingoGame;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.settings.BingoGamemode;
import io.github.steaf23.bingoreloaded.slatt.SlattMenu;
import io.github.steaf23.bingoreloaded.slatt.SlattScoring;
import io.github.steaf23.bingoreloaded.slatt.SlattStandings;
import io.github.steaf23.bingoreloaded.slatt.SlattUi;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import io.github.steaf23.bingoreloaded.tasks.data.ItemTask;
import io.github.steaf23.bingoreloaded.util.timer.GameTimer;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** 任务卡菜单：中间是卡片，左边是各队分数，右边和下边是每条线的进度。 */
public class GenericCardMenu extends SlattMenu implements CardMenu {
    protected final CardSize size;
    protected final BingoGamemode mode;
    protected List<GameTask> tasks;
    /** 卡片左上角所在的列和行。 */
    private final int left;
    private final int top;
    private Component[] infoText = new Component[0];
    @Nullable
    private BingoSession session;
    @Nullable
    private BingoTeam owner;

    public GenericCardMenu(MenuBoard menuBoard, BingoGamemode mode, CardSize cardSize) {
        super(menuBoard, "任务卡", cardSize == CardSize.X5 ? 6 : 5);
        this.size = cardSize;
        this.mode = mode;
        this.left = cardSize.leftSpacing;
        this.top = cardSize == CardSize.X5 ? 0 : 1;
        this.tasks = new ArrayList<>();
        this.setMaxStackSizeOverride(64);
    }

    /** owner 是这张卡所属的队伍；所有队伍共用一张卡的模式传 null。 */
    public void setSlattContext(@Nullable BingoSession session, @Nullable BingoTeam owner) {
        this.session = session;
        this.owner = owner;
    }

    @Override
    public void updateTasks(List<GameTask> tasks) {
        this.tasks = tasks;
        if (!this.getInventory().getViewers().isEmpty()) {
            this.refresh();
        }
    }

    @Override
    public CardMenu copy() {
        GenericCardMenu copy = new GenericCardMenu(this.getMenuBoard(), this.mode, this.size);
        copy.setSlattContext(this.session, this.owner);
        return copy;
    }

    @Override
    public void setInfo(Component name, Component... description) {
        this.infoText = description;
    }

    @Override
    protected void draw() {
        int n = this.size.size;

        for (int i = 0; i < Math.min(this.tasks.size(), this.size.fullCardSize); i++) {
            this.addItem(this.getItemFromTask(i).setSlot(this.left + i % n, this.top + i / n));
        }

        BingoGame game = SlattStandings.game(this.session);
        List<Component> info = new ArrayList<>();
        if (game != null) {
            info.add(SlattUi.field("时间", GameTimer.getTimeAsString(game.getGameTime())));
            info.add(SlattUi.field("目标", SlattRules.goal(game.getSettings())));
            this.drawTeams();
            if ((this.scoring() != null || this.mode == BingoGamemode.LINE) && this.owner != null && this.tasks.size() >= this.size.fullCardSize) {
                this.drawLines(this.scoring());
            }
        }

        ItemTemplate infoItem = new ItemTemplate(8, Material.CLOCK, this.mode.asComponent().decorate(TextDecoration.BOLD), info.toArray(Component[]::new));
        if (this.scoring() != null) {
            infoItem.addDescription(
                "rules",
                1,
                SlattUi.text("完成任务得 1 分，丢了扣 1 分", SlattUi.MUTED),
                SlattUi.text("连线按先后加 5、4、3、1 分", SlattUi.MUTED)
            );
        } else if (this.mode == BingoGamemode.LINE) {
            infoItem.addDescription("rules", 1, SlattUi.text("横、竖、斜都算，完成后丢了也没关系", SlattUi.MUTED));
        } else {
            infoItem.addDescription("rules", 1, this.infoText);
        }

        this.addItem(infoItem);
        this.addItem(SlattUi.button(17, Material.OAK_SIGN, "图例", this.legend()));
        if (this.session != null) {
            this.addAction(SlattUi.button(26, Material.WRITTEN_BOOK, "规则", SlattUi.field("获胜", SlattRules.goal(SlattStandings.settings(this.session))), SlattUi.hint("点击看完整规则")), args -> {
                Player player = (Player)args.player();
                this.getMenuBoard().closeAll(player);
                SlattRules.open(player, SlattStandings.settings(this.session));
            });
        }

        this.backButton(this.rows * 9 - 1);
    }

    private Component[] legend() {
        if (this.mode == BingoGamemode.LINE) {
            return new Component[]{
                SlattUi.text("绿色玻璃：已完成", SlattUi.GOOD),
                SlattUi.text("物品图标：还没完成", SlattUi.TEXT),
                SlattUi.text("卡片外圈的玻璃：每条线的进度", SlattUi.GOLD)
            };
        }

        if (this.mode == BingoGamemode.LOCKOUT) {
            return new Component[]{
                SlattUi.text("队伍颜色的玻璃：被这队抢到", SlattUi.GOOD),
                SlattUi.text("物品图标：还没人完成", SlattUi.TEXT),
                SlattUi.text("结构空位：这队被淘汰，任务作废", SlattUi.MUTED)
            };
        }

        if (this.scoring() == null) {
            return this.owner != null
                ? new Component[]{SlattUi.text("绿色玻璃：已完成", SlattUi.GOOD), SlattUi.text("物品图标：还没完成", SlattUi.TEXT)}
                : new Component[]{SlattUi.text("队伍颜色的玻璃：被这队完成", SlattUi.GOOD), SlattUi.text("物品图标：还没人完成", SlattUi.TEXT)};
        }

        return new Component[]{
            SlattUi.text("绿色玻璃：已完成，还拿在手里", SlattUi.GOOD),
            SlattUi.text("发光的物品：完成过但丢了，要找回来", SlattUi.BAD),
            SlattUi.text("普通物品：还没完成", SlattUi.TEXT),
            SlattUi.text("卡片外圈的玻璃：每条线的进度", SlattUi.GOLD)
        };
    }

    private void drawTeams() {
        List<BingoTeam> ranked = SlattStandings.ranked(this.session);

        for (int row = 0; row < Math.min(this.rows - 1, ranked.size()); row++) {
            BingoTeam team = ranked.get(row);
            int score = SlattStandings.score(this.session, team);
            int rank = SlattStandings.rank(this.session, ranked, team);
            ItemTemplate item = new ItemTemplate(
                0,
                row,
                SlattUi.dyed(team.getColor(), "BANNER"),
                team.getColoredName(),
                SlattUi.field("名次", SlattUi.bold("第 " + rank + " 名", SlattUi.rankColor(rank))),
                SlattUi.field("得分", SlattStandings.scoreText(this.session, team)),
                SlattUi.field("任务", SlattStandings.activeTasks(this.session, team) + " / " + SlattStandings.totalTasks(this.session))
            );
            if (team.equals(this.owner)) {
                item.addDescription("owner", 1, SlattUi.text("✔ 这是这队的卡片", SlattUi.GOOD));
            }

            this.addItem(item.setAmount(Math.clamp(score, 1, 64)).setGlowing(team.equals(this.owner)));
        }
    }

    /** 右边是各行，下边是各列，下方两个角是对角线。 */
    private void drawLines(@Nullable SlattScoring scoring) {
        int n = this.size.size;

        for (int i = 0; i < n; i++) {
            this.drawLine(scoring, this.left + n, this.top + i, "r" + i, "第 " + (i + 1) + " 行");
            this.drawLine(scoring, this.left + i, this.top + n, "c" + i, "第 " + (i + 1) + " 列");
        }

        this.drawLine(scoring, this.left + n, this.top + n, "d1", "对角线 ↘");
        this.drawLine(scoring, this.left - 1, this.top + n, "d2", "对角线 ↙");
    }

    private void drawLine(@Nullable SlattScoring scoring, int x, int y, String line, String name) {
        int n = this.size.size;
        int done = 0;

        for (int index : SlattScoring.lineCells(line, n)) {
            if (scoring == null ? this.tasks.get(index).isCompletedBy(this.owner) : scoring.ownedBy(this.owner, this.tasks, index)) {
                done++;
            }
        }

        boolean awarded = scoring == null ? done == n : scoring.isLineAwarded(this.owner, line);
        Component status;
        if (scoring == null) {
            status = awarded ? SlattUi.text("✔ 已经连成", SlattUi.GOOD) : SlattUi.text("还差 " + (n - done) + " 格", SlattUi.MUTED);
        } else {
            status = awarded ? SlattUi.text("✔ 连线加分已拿到", SlattUi.GOOD) : SlattUi.text("现在连上加 " + scoring.nextLineBonus(line) + " 分", SlattUi.MUTED);
        }

        Material pane;
        if (awarded) {
            pane = Material.LIME_STAINED_GLASS_PANE;
        } else if (done == n - 1) {
            pane = Material.ORANGE_STAINED_GLASS_PANE;
        } else {
            pane = done > 0 ? Material.YELLOW_STAINED_GLASS_PANE : Material.WHITE_STAINED_GLASS_PANE;
        }

        this.addItem(
            new ItemTemplate(
                    x,
                    y,
                    pane,
                    SlattUi.bold(name, awarded ? SlattUi.GOOD : SlattUi.GOLD),
                    SlattUi.field("进度", SlattUi.bar(awarded ? SlattUi.GOOD : SlattUi.GOLD, done, n, n).append(SlattUi.text(" " + done + "/" + n, SlattUi.TEXT))),
                    status
                )
                .setGlowing(awarded)
        );
    }

    @Nullable
    private SlattScoring scoring() {
        return this.session == null ? null : this.session.getScoring();
    }

    @NotNull
    public ItemTemplate getItemFromTask(int taskIndex) {
        return this.decorate(this.tasks.get(taskIndex), this.tasks.get(taskIndex).toItem());
    }

    /** 按完成和持有情况换图标、加说明。 */
    protected ItemTemplate decorate(GameTask task, ItemTemplate item) {
        BingoTeam completedTeam = task.getCompletedTeam().orElse(null);
        if (task.isVoided()) {
            return item;
        }

        if (this.owner == null && completedTeam != null) {
            return item.setMaterial(SlattUi.dyed(completedTeam.getColor(), "STAINED_GLASS_PANE"));
        }

        SlattScoring scoring = this.scoring();
        if (scoring == null || task.type != GameTask.TaskType.ITEM) {
            return item;
        }

        Material material = ((ItemTask)task.data).material();
        List<Component> holders = new ArrayList<>();

        for (BingoTeam team : SlattStandings.ranked(this.session)) {
            if (scoring.isHolding(team, material)) {
                holders.add(Component.empty().append(SlattUi.mark(team.getColor())).append(SlattUi.teamName(team)));
            }
        }

        if (completedTeam != null && !scoring.isHolding(completedTeam, material)) {
            Long lostAt = scoring.getLossTime(completedTeam, material);
            item.setMaterial(material);
            item.setName(task.data.getName().color(SlattUi.BAD).decorate(TextDecoration.BOLD));
            item.addDescription(
                "lost",
                -1,
                SlattUi.text(lostAt == null ? "✘ 已丢失" : "✘ 已丢失（" + GameTimer.getTimeAsString(lostAt) + "）", SlattUi.BAD),
                SlattUi.text("重新拿到就能加回 1 分", SlattUi.MUTED)
            );
        }

        if (!holders.isEmpty()) {
            holders.addFirst(SlattUi.text("现在持有", SlattUi.MUTED));
            item.addDescription("holders", 100, holders.toArray(Component[]::new));
        }

        return item;
    }
}
