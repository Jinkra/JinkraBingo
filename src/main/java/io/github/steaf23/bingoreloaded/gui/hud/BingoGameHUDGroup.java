package io.github.steaf23.bingoreloaded.gui.hud;

import io.github.steaf23.bingoreloaded.cards.BingoTaskCard;
import io.github.steaf23.bingoreloaded.slatt.SlattRules;
import io.github.steaf23.bingoreloaded.data.ScoreboardData;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.gameloop.phase.BingoGame;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.settings.BingoSettings;
import io.github.steaf23.bingoreloaded.slatt.SlattScoring;
import io.github.steaf23.bingoreloaded.slatt.SlattStandings;
import io.github.steaf23.bingoreloaded.slatt.SlattUi;
import io.github.steaf23.bingoreloaded.util.timer.GameTimer;
import io.github.steaf23.playerdisplay.scoreboard.HUDRegistry;
import io.github.steaf23.playerdisplay.scoreboard.PlayerHUD;
import io.github.steaf23.playerdisplay.scoreboard.PlayerHUDGroup;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;

public class BingoGameHUDGroup extends PlayerHUDGroup {
    /** 整块计分板的宽度，按空格数算（一个空格 4 像素），比标题略宽。 */
    private static final int WIDTH = 27;
    private static final int INDENT = 3;
    /** 进度条和名次写在同一行时最长多少。 */
    private static final int INLINE_CELLS = 10;
    private final BingoSession session;
    private final boolean showPlayerNames;
    private final ScoreboardData.SidebarTemplate template;

    public BingoGameHUDGroup(HUDRegistry registry, BingoSession session, boolean showPlayerNames) {
        super(registry);
        this.addSidebarArgument("divider", SlattUi.divider(WIDTH));
        this.session = session;
        this.showPlayerNames = showPlayerNames;
        this.template = new ScoreboardData().loadTemplate("game", this.registeredFields);
    }

    public void updateWinScore(BingoSettings settings) {
        this.addSidebarArgument("win_goal", SlattUi.bold(SlattRules.goal(settings), SlattUi.GOLD));
        this.addSidebarArgument("gamemode", SlattUi.text(SlattRules.modeName(settings), SlattUi.GOLD));
        this.addSidebarArgument("card_size", settings.size().asComponent().color(SlattUi.TEXT));
        this.updateVisible();
    }

    @Override
    public void updateVisible() {
        if (this.session.phase() instanceof BingoGame game) {
            String time = GameTimer.getTimeAsString(game.getGameTime());
            this.addSidebarArgument("time", game.isPaused() ? SlattUi.bold("暂停 " + time, SlattUi.GOLD) : SlattUi.bold(time, SlattUi.TEXT));
        }

        super.updateVisible();
    }

    public void updateTeamScores() {
        if (!this.session.isRunning()) {
            return;
        }

        List<BingoTeam> ranked = SlattStandings.ranked(this.session);
        int goal = SlattStandings.goal(this.session);
        int spaceLeft = 15 - this.template.lines().length;
        // 每队三行：名次、进度、成员；放不下时进度挪到名次后面，还放不下就不写成员
        int perTeam = ranked.isEmpty() ? 0 : spaceLeft / ranked.size();
        boolean names = this.showPlayerNames && perTeam >= 2;
        boolean ownRow = goal > 0 && perTeam >= (names ? 3 : 2);
        List<Component> heads = new ArrayList<>();
        List<Component> scores = new ArrayList<>();
        int inlineCells = INLINE_CELLS;

        for (BingoTeam team : ranked) {
            int rank = SlattStandings.rank(this.session, ranked, team);
            Component head = Component.empty()
                .append(SlattUi.bold(rank + " ", SlattUi.rankColor(rank)))
                .append(SlattUi.mark(team.getColor()))
                .append(team.getColoredName());
            Component score = SlattStandings.scoreText(this.session, team);
            heads.add(head);
            scores.add(score);
            // 名字和分数两边各留一个空格
            inlineCells = Math.min(inlineCells, WIDTH - 2 - Math.ceilDiv(width(head, false) + width(score, false), 4));
        }

        List<Component> info = new ArrayList<>();

        for (int i = 0; i < ranked.size(); i++) {
            BingoTeam team = ranked.get(i);
            int score = Math.max(0, SlattStandings.score(this.session, team));
            Component head = heads.get(i);
            if (goal > 0 && !ownRow && inlineCells >= 4) {
                head = head.append(Component.text(" ")).append(SlattUi.progress(team.getColor(), score, goal, inlineCells));
            }

            info.add(SlattUi.line(head, scores.get(i)));
            if (ownRow) {
                info.add(Component.text(" ".repeat(INDENT)).append(SlattUi.progress(team.getColor(), score, goal, WIDTH - INDENT)));
            }

            if (names) {
                info.add(SlattUi.text(" ".repeat(INDENT) + memberText(team.getMemberNames().stream().sorted().toList(), (WIDTH - INDENT) * 4), SlattUi.MUTED));
            }
        }

        this.addSidebarArgument("team_info", info.toArray(Component[]::new));
        this.updateVisible();
    }

    /** 成员名放得下就全写，放不下写成“名字、名字…等 N 人”。 */
    static String memberText(List<String> names, int room) {
        String all = String.join("、", names);
        if (width(all) <= room) {
            return all;
        }

        String suffix = "…等" + names.size() + "人";
        int left = room - width(suffix);
        String shown = names.getFirst();

        for (int n = 2; n < names.size() && width(String.join("、", names.subList(0, n))) <= left; n++) {
            shown = String.join("、", names.subList(0, n));
        }

        while (width(shown) > left) {
            shown = shown.substring(0, shown.length() - 1);
        }

        return shown + suffix;
    }

    /** 细体字的像素宽度：空格和色条 4，汉字和全角标点 9，其他 5。 */
    private static int width(String text) {
        return text.chars().map(c -> c == ' ' || c == '▌' ? 4 : c < 0x2000 ? 5 : 9).sum();
    }

    private static int width(Component text, boolean bold) {
        TextDecoration.State own = text.decoration(TextDecoration.BOLD);
        boolean isBold = own == TextDecoration.State.NOT_SET ? bold : own == TextDecoration.State.TRUE;
        int width = text instanceof TextComponent t ? width(t.content()) + (isBold ? t.content().length() : 0) : 0;

        for (Component child : text.children()) {
            width += width(child, isBold);
        }

        return width;
    }

    public void setup(BingoSettings settings) {
        this.updateTeamScores();
        this.updateWinScore(settings);
    }

    private Map<String, Component[]> personalArguments(Player player) {
        BingoParticipant participant = this.session.teamManager.getPlayerAsParticipant(player);
        BingoTeam team = participant == null ? null : participant.getTeam();
        if (team == null) {
            return Map.of("my_info", new Component[]{SlattUi.text("正在旁观", SlattUi.MUTED)});
        }

        SlattScoring scoring = this.session.getScoring();
        Component tasks = SlattUi.text(SlattStandings.activeTasks(this.session, team) + "/" + SlattStandings.totalTasks(this.session), SlattUi.TEXT);
        if (scoring != null) {
            tasks = tasks.append(SlattUi.text(" · " + scoring.getLineCount(team) + " 线", SlattUi.MUTED));
        } else if (SlattStandings.lineCard(this.session, team) instanceof BingoTaskCard card) {
            tasks = tasks.append(SlattUi.text(" · " + card.countLines(team) + " 线", SlattUi.MUTED));
        }

        return Map.of(
            "my_info",
            new Component[]{
                SlattUi.line(SlattUi.text("我的队伍", SlattUi.MUTED), team.getColoredName()), SlattUi.line(SlattUi.text("任务", SlattUi.MUTED), tasks)
            }
        );
    }

    @Override
    protected PlayerHUD createHUDForPlayer(Player player) {
        return new TemplatedPlayerHUD(player, "Team Score", this.template) {
            @Override
            protected Map<String, Component[]> personalArguments(Player viewer) {
                return BingoGameHUDGroup.this.personalArguments(viewer);
            }
        };
    }
}
