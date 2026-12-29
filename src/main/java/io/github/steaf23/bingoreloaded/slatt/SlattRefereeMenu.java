package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.gameloop.phase.BingoGame;
import io.github.steaf23.bingoreloaded.gui.inventory.AdminBingoMenu;
import io.github.steaf23.bingoreloaded.gui.inventory.TeamSelectionMenu;
import io.github.steaf23.bingoreloaded.player.BingoPlayer;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.settings.BingoSettings;
import io.github.steaf23.bingoreloaded.util.timer.CountdownTimer;
import io.github.steaf23.bingoreloaded.util.timer.GameTimer;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** 裁判面板首页，/bingo admin 打开。上面一排是各个分页，下面是对局进度。 */
public class SlattRefereeMenu extends SlattMenu {
    private final BingoSession session;

    public SlattRefereeMenu(MenuBoard board, BingoSession session) {
        super(board, "裁判面板", 6);
        this.session = session;
    }

    @Override
    protected void draw() {
        BingoGame game = SlattStandings.game(this.session);
        this.addItem(SlattUi.button(4, Material.CLOCK, "当前状态", this.status(game)));
        BingoSettings settings = SlattStandings.settings(this.session);
        this.addAction(
            SlattUi.button(
                10,
                Material.COMPARATOR,
                "对局设置",
                SlattUi.field("模式", settings.mode().asComponent()),
                SlattUi.field("获胜", SlattRules.goal(settings)),
                SlattUi.hint("点击修改")
            ),
            args -> new AdminBingoMenu(this.getMenuBoard(), this.session).open(args.player())
        );
        this.addAction(
            SlattUi.button(12, Material.TARGET, "分数与任务", SlattUi.text("给队伍加减分，或改任务的完成情况", SlattUi.MUTED), SlattUi.hint("点击打开")),
            args -> new SlattScoreMenu(this.getMenuBoard(), this.session).open(args.player())
        );
        this.addAction(
            SlattUi.head(
                14,
                this.viewer,
                SlattUi.bold("玩家数据", SlattUi.GOLD),
                SlattUi.field("参赛", this.session.teamManager.getParticipantCount() + " 人"),
                SlattUi.text("血量、位置、背包，补发卡片", SlattUi.MUTED),
                SlattUi.hint("点击打开")
            ),
            args -> new SlattPlayersMenu(this.getMenuBoard(), this.session).open(args.player())
        );
        this.addAction(
            SlattUi.button(16, Material.RECOVERY_COMPASS, "直播面板", SlattUi.text("跟拍、排行、物品追踪", SlattUi.MUTED), SlattUi.hint("点击打开")),
            args -> new SlattConsoleMenu(this.getMenuBoard(), this.session).open(args.player())
        );
        this.drawProgress(game);
        this.drawPeople();
        this.backButton(49);
    }

    private Component[] status(BingoGame game) {
        List<Component> lore = new ArrayList<>();
        if (game == null) {
            lore.add(this.session.phase() instanceof io.github.steaf23.bingoreloaded.gameloop.phase.PregameLobby
                ? SlattUi.text("等待开始", SlattUi.GOLD)
                : SlattUi.text("本局已结束，正在准备下一局", SlattUi.MUTED));
        } else {
            lore.add(game.isPaused() ? SlattUi.text("已暂停", SlattUi.BAD) : SlattUi.text("对局进行中", SlattUi.GOOD));
            lore.add(SlattUi.field(game.getSettings().useCountdown() ? "剩余" : "用时", GameTimer.getTimeAsString(game.getGameTime())));
        }

        List<BingoTeam> ranked = SlattStandings.ranked(this.session);

        for (BingoTeam team : ranked) {
            Component value = game == null
                ? SlattUi.text("  " + team.getMembers().size() + " 人", SlattUi.TEXT)
                : Component.text("  ").append(SlattStandings.scoreText(this.session, team));
            lore.add(Component.empty().append(SlattUi.mark(team.getColor())).append(SlattUi.teamName(team)).append(value));
        }

        return lore.toArray(Component[]::new);
    }

    private void drawProgress(BingoGame game) {
        if (game == null) {
            this.addAction(
                SlattUi.button(28, Material.LIME_CONCRETE, "开始游戏", SlattUi.text("至少要有 2 支队伍", SlattUi.MUTED), SlattUi.hint("点击开始")), args -> {
                    this.getMenuBoard().closeAll(args.player());
                    this.session.startGame();
                }
            );
            this.addItem(SlattUi.button(30, Material.GRAY_DYE, "暂停比赛", SlattUi.none("开局后可用")));
            this.addItem(SlattUi.button(32, Material.GRAY_DYE, "调整时间", SlattUi.none("开局后可用")));
            this.addItem(SlattUi.button(34, Material.GRAY_DYE, "加赛", SlattUi.none("开局后可用")));
            return;
        }

        this.addAction(
            SlattUi.button(28, Material.RED_CONCRETE, "结束游戏", SlattUi.text("本局直接结束，没有胜者", SlattUi.MUTED), SlattUi.hint("按住 Shift 点击，确认结束")), args -> {
                if (args.clickType().isShiftClick()) {
                    this.session.endGame();
                    this.refresh();
                }
            }
        );
        if (!game.hasStarted()) {
            this.addItem(SlattUi.button(30, Material.GRAY_DYE, "暂停比赛", SlattUi.none("开局倒数中")));
        } else {
            boolean paused = game.isPaused();
            this.addAction(
                SlattUi.button(
                        30,
                        paused ? Material.LIME_DYE : Material.BLUE_ICE,
                        paused ? "继续比赛" : "暂停比赛",
                        SlattUi.text("暂停时计时停下，选手不能动、不会受伤、不计分", SlattUi.MUTED),
                        SlattUi.hint(paused ? "点击继续" : "点击暂停")
                    )
                    .setGlowing(paused),
                args -> {
                    game.setPaused(!game.isPaused());
                    this.refresh();
                }
            );
        }

        if (game.hasStarted() && game.getTimer() instanceof CountdownTimer) {
            this.addAction(
                SlattUi.button(
                    32,
                    Material.CLOCK,
                    "调整时间",
                    SlattUi.field("剩余", GameTimer.getTimeAsString(game.getGameTime())),
                    SlattUi.hint("左键加 1 分钟，右键减 1 分钟"),
                    SlattUi.hint("按住 Shift，每次 5 分钟")
                ),
                args -> {
                    int minutes = (args.clickType().isShiftClick() ? 5 : 1) * (args.clickType().isRightClick() ? -1 : 1);
                    game.addTime(minutes * 60);
                    this.refresh();
                }
            );
        } else {
            this.addItem(SlattUi.button(32, Material.GRAY_DYE, "调整时间", SlattUi.none(game.hasStarted() ? "这局不限时" : "开局倒数中")));
        }

        if (game.isActive() && game.getDeathMatchTask() == null) {
            this.addAction(
                SlattUi.button(
                    34, Material.TNT, "加赛", SlattUi.text("随机出一个物品，先拿到的队伍直接获胜", SlattUi.MUTED), SlattUi.hint("按住 Shift 点击，确认加赛")
                ),
                args -> {
                    if (args.clickType().isShiftClick()) {
                        this.getMenuBoard().closeAll(args.player());
                        game.startDeathMatch(3);
                    }
                }
            );
        } else {
            this.addItem(SlattUi.button(34, Material.GRAY_DYE, "加赛", SlattUi.none(game.getDeathMatchTask() != null ? "正在加赛" : "现在不能加赛")));
        }
    }

    private void drawPeople() {
        this.addAction(
            SlattUi.button(37, Material.WHITE_BANNER, "加入队伍", SlattUi.text("裁判自己也要参赛时用", SlattUi.MUTED), SlattUi.hint("点击选择队伍")),
            args -> TeamSelectionMenu.show(this.getMenuBoard(), this.session, (Player)args.player())
        );
        boolean out = SlattBroadcasters.isBroadcaster(this.viewer.getUniqueId());
        this.addAction(
            SlattUi.button(
                    39,
                    Material.ENDER_EYE,
                    "我不参赛",
                    SlattUi.field("现在", out ? SlattUi.text("只旁观", SlattUi.GOOD) : SlattUi.none("会被分到队伍里")),
                    SlattUi.text("和直播成员一样：旁观，开局不分队", SlattUi.MUTED),
                    SlattUi.hint("点击切换")
                )
                .setGlowing(out),
            args -> {
                new SlattBroadcasterMenu(this.getMenuBoard(), this.session).toggle(this.viewer, this.viewer);
                this.refresh();
            }
        );
        this.addAction(
            SlattUi.button(41, Material.NAME_TAG, "直播成员", SlattUi.field("总数", SlattBroadcasters.count() + " 人"), SlattUi.text("可以用直播控制台，不参赛", SlattUi.MUTED), SlattUi.hint("点击管理")),
            args -> new SlattBroadcasterMenu(this.getMenuBoard(), this.session).open(args.player())
        );
        if (this.viewer.isOp()) {
            this.addAction(
                SlattUi.button(43, Material.SHIELD, "裁判成员", SlattUi.field("总数", SlattReferees.all().size() + " 人"), SlattUi.text("可以用裁判面板", SlattUi.MUTED), SlattUi.hint("点击管理")),
                args -> new SlattRefereeMemberMenu(this.getMenuBoard()).open(args.player())
            );
        } else {
            this.addItem(SlattUi.button(43, Material.SHIELD, "裁判成员", SlattUi.field("总数", SlattReferees.all().size() + " 人"), SlattUi.none("只有 OP 能改")));
        }

        if (SlattStandings.game(this.session) instanceof BingoGame game) {
            this.addAction(
                SlattUi.button(47, Material.SADDLE, "中途加入", SlattUi.text("让来晚的玩家加入这一局", SlattUi.MUTED), SlattUi.hint("点击选人")),
                args -> new SlattLateJoinMenu(this.getMenuBoard(), this.session).open(args.player())
            );
            this.addAction(
                SlattUi.button(51, Material.FILLED_MAP, "给所有人补发卡片", SlattUi.text("任务卡和规则卡各一张，旧的收回", SlattUi.MUTED), SlattUi.hint("点击补发")),
                args -> this.session.teamManager.getParticipants().forEach(p -> {
                    if (p instanceof BingoPlayer) {
                        game.giveCard(p);
                    }
                })
            );
        }
    }
}
