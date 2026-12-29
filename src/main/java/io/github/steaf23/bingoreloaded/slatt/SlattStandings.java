package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.bingoreloaded.settings.BingoGamemode;
import io.github.steaf23.bingoreloaded.cards.BingoTaskCard;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.Component;
import io.github.steaf23.bingoreloaded.cards.TaskCard;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.gameloop.phase.BingoGame;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.settings.BingoSettings;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/** 各处显示用的名次、分数和目标，比分模式按积分，其他模式按完成数。 */
public final class SlattStandings {
    private SlattStandings() {
    }

    /** 比名次用的数。连线模式先比连成几条线，再比最接近的那条线，折算成格数。 */
    public static int score(BingoSession session, BingoTeam team) {
        SlattScoring scoring = session.getScoring();
        if (scoring != null) {
            return scoring.getPoints(team);
        }

        BingoTaskCard lines = lineCard(session, team);
        return lines != null ? lines.countLines(team) * lines.size.size + lines.bestOpenLine(team) : team.getCompleteCount();
    }

    /** 给人看的分数，比如“12 分”“3 项”“1 线 · 4/5”。 */
    public static Component scoreText(BingoSession session, BingoTeam team) {
        BingoTaskCard lines = lineCard(session, team);
        if (lines == null) {
            return SlattUi.bold(Integer.toString(score(session, team)), SlattUi.TEXT).append(plain(" " + unit(session)));
        }

        String best = lines.bestOpenLine(team) + "/" + lines.size.size;
        int count = lines.countLines(team);
        return settings(session).effectiveLineGoal() == 1 && count == 0
            ? SlattUi.bold(best, SlattUi.TEXT).append(plain(" 格"))
            : SlattUi.bold(Integer.toString(count), SlattUi.TEXT).append(plain(" 线 · " + best));
    }

    private static Component plain(String text) {
        return SlattUi.text(text, SlattUi.MUTED).decoration(TextDecoration.BOLD, false);
    }

    /** 连线模式下这队的卡片，其他模式返回 null。 */
    @Nullable
    public static BingoTaskCard lineCard(BingoSession session, BingoTeam team) {
        return settings(session).mode() == BingoGamemode.LINE && team.getCard().orElse(null) instanceof BingoTaskCard card ? card : null;
    }

    public static String unit(BingoSession session) {
        return session.getScoring() != null ? "分" : "项";
    }

    /** 达到多少算赢；没有固定目标时返回 0。 */
    public static int goal(BingoSession session) {
        if (session.getScoring() != null) {
            return session.getScoring().getWinScore();
        }

        BingoSettings settings = settings(session);
        return switch (settings.mode()) {
            case LINE -> settings.effectiveLineGoal() * settings.size().size;
            case HOTSWAP -> settings.useScoreAsWinCondition() ? settings.hotswapGoal() : 0;
            case COMPLETE -> Math.min(settings.completeGoal(), settings.size().fullCardSize);
            case LOCKOUT, REGULAR -> settings.size().fullCardSize;
        };
    }

    public static BingoSettings settings(BingoSession session) {
        return session.phase() instanceof BingoGame game ? game.getSettings() : session.settingsBuilder.view();
    }

    /** 有人的队伍，从高到低；同分按固定的队伍顺序，免得来回跳。 */
    public static List<BingoTeam> ranked(BingoSession session) {
        List<BingoTeam> teams = new ArrayList<>(session.teamManager.getActiveTeams().getTeams());
        teams.removeIf(t -> t.getMembers().isEmpty());
        teams.sort(
            Comparator.<BingoTeam>comparingInt(t -> -score(session, t))
                .thenComparingInt(t -> SlattTeams.indexOf(t.getIdentifier()))
                .thenComparing(BingoTeam::getIdentifier)
        );
        return teams;
    }

    /** 名次，同分并列。 */
    public static int rank(BingoSession session, List<BingoTeam> ranked, BingoTeam team) {
        int score = score(session, team);
        return 1 + (int)ranked.stream().filter(t -> score(session, t) > score).count();
    }

    /** 现在算数的任务数：比分模式不含已丢失的。 */
    public static int activeTasks(BingoSession session, BingoTeam team) {
        TaskCard card = team.getCard().orElse(null);
        if (card == null) {
            return 0;
        }

        SlattScoring scoring = session.getScoring();
        return scoring != null ? scoring.countOwned(team, card.getTasks()) : team.getCompleteCount();
    }

    public static int totalTasks(BingoSession session) {
        return settings(session).size().fullCardSize;
    }

    @Nullable
    public static BingoGame game(@Nullable BingoSession session) {
        return session != null && session.phase() instanceof BingoGame game ? game : null;
    }
}
