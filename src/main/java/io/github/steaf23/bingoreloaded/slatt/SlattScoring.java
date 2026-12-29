package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.bingoreloaded.cards.TaskCard;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import io.github.steaf23.bingoreloaded.tasks.data.ItemTask;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

public final class SlattScoring {
    public static final int BONUS_FIRST = 5;
    public static final int BONUS_SECOND = 4;
    public static final int BONUS_THIRD = 3;
    public static final int BONUS_REST = 1;
    private final Map<String, Integer> points = new HashMap<>();
    private final Map<String, Set<String>> awardedLines = new HashMap<>();
    private final Map<String, Integer> lineCompletionRank = new HashMap<>();
    private final int winScore;
    private final Map<String, Set<Material>> heldItems = new HashMap<>();
    private final Map<String, Long> lossTimes = new HashMap<>();

    public SlattScoring(int winScore) {
        this.winScore = winScore;
    }

    public int getWinScore() {
        return this.winScore;
    }

    public int getPoints(BingoTeam team) {
        return this.points.getOrDefault(team.getIdentifier(), 0);
    }

    public int getLineCount(BingoTeam team) {
        return this.awardedLines.getOrDefault(team.getIdentifier(), Set.of()).size();
    }

    public void addPoints(BingoTeam team, int amount) {
        this.points.merge(team.getIdentifier(), amount, Integer::sum);
    }

    private static String lossKey(BingoTeam team, Material material) {
        return team.getIdentifier() + ":" + material.name();
    }

    public boolean isHolding(BingoTeam team, Material material) {
        return this.heldItems.getOrDefault(team.getIdentifier(), Set.of()).contains(material);
    }

    public Long getLossTime(BingoTeam team, Material material) {
        return this.isHolding(team, material) ? null : this.lossTimes.get(lossKey(team, material));
    }

    public boolean gainItem(BingoTeam team, Material material) {
        Set<Material> held = this.heldItems.computeIfAbsent(team.getIdentifier(), k -> new HashSet<>());
        if (!held.add(material)) {
            return false;
        } else {
            this.lossTimes.remove(lossKey(team, material));
            this.addPoints(team, 1);
            return true;
        }
    }

    public boolean loseItem(BingoTeam team, Material material, long gameTime) {
        Set<Material> held = this.heldItems.get(team.getIdentifier());
        if (held != null && held.remove(material)) {
            this.lossTimes.put(lossKey(team, material), gameTime);
            this.addPoints(team, -1);
            return true;
        } else {
            return false;
        }
    }

    public void reset() {
        this.points.clear();
        this.awardedLines.clear();
        this.heldItems.clear();
        this.lossTimes.clear();
        this.lineCompletionRank.clear();
    }

    public SlattScoring.LineAward awardNewLines(BingoTeam team, TaskCard card) {
        Set<String> already = this.awardedLines.computeIfAbsent(team.getIdentifier(), k -> new HashSet<>());
        List<String> newLines = this.findCompletedLines(team, card);
        newLines.removeIf(already::contains);
        if (newLines.isEmpty()) {
            return new SlattScoring.LineAward(0, 0);
        } else {
            int bonusTotal = 0;

            for (String line : newLines) {
                already.add(line);
                int rank = this.lineCompletionRank.getOrDefault(line, 0) + 1;
                this.lineCompletionRank.put(line, rank);
                bonusTotal += bonusForRank(rank);
            }

            this.addPoints(team, bonusTotal);
            return new SlattScoring.LineAward(newLines.size(), bonusTotal);
        }
    }

    public static int bonusForRank(int rank) {
        return switch (rank) {
            case 1 -> 5;
            case 2 -> 4;
            case 3 -> 3;
            default -> 1;
        };
    }

    public boolean isLineAwarded(BingoTeam team, String line) {
        return this.awardedLines.getOrDefault(team.getIdentifier(), Set.of()).contains(line);
    }

    /** 下一支连上这条线的队伍能加几分。 */
    public int nextLineBonus(String line) {
        return bonusForRank(this.lineCompletionRank.getOrDefault(line, 0) + 1);
    }

    /** 一条线经过的格子：r 行、c 列、d1 和 d2 是对角线。 */
    public static List<Integer> lineCells(String line, int n) {
        List<Integer> cells = new ArrayList<>();
        int index = line.charAt(1) - '0';

        for (int i = 0; i < n; i++) {
            cells.add(switch (line.charAt(0)) {
                case 'r' -> n * index + i;
                case 'c' -> n * i + index;
                default -> index == 1 ? i * (n + 1) : (i + 1) * (n - 1);
            });
        }

        return cells;
    }

    /** 一张卡上的所有线，先行列后对角线。 */
    public static List<String> lineIds(int n) {
        List<String> ids = new ArrayList<>();

        for (int i = 0; i < n; i++) {
            ids.add("r" + i);
            ids.add("c" + i);
        }

        ids.add("d1");
        ids.add("d2");
        return ids;
    }

    public List<String> findCompletedLines(BingoTeam team, TaskCard card) {
        List<GameTask> tasks = card.getTasks();
        List<String> lines = lineIds(card.size.size);
        lines.removeIf(line -> !lineCells(line, card.size.size).stream().allMatch(cell -> this.ownedBy(team, tasks, cell)));
        return lines;
    }

    public boolean hasReachedWinScore(BingoTeam team) {
        return this.getPoints(team) >= this.winScore;
    }

    public List<BingoTeam> sortedByPoints(Iterable<BingoTeam> teams) {
        List<BingoTeam> result = new ArrayList<>();

        for (BingoTeam t : teams) {
            result.add(t);
        }

        result.sort(Comparator.comparingInt(this::getPoints).reversed());
        return result;
    }

    public int countOwned(BingoTeam team, List<GameTask> tasks) {
        int count = 0;

        for (int i = 0; i < tasks.size(); i++) {
            if (this.ownedBy(team, tasks, i)) {
                count++;
            }
        }

        return count;
    }

    public boolean ownedBy(BingoTeam team, List<GameTask> tasks, int index) {
        if (index >= 0 && index < tasks.size()) {
            GameTask task = tasks.get(index);
            if (!task.isCompletedBy(team)) {
                return false;
            } else {
                return task.type == GameTask.TaskType.ITEM ? this.isHolding(team, ((ItemTask)task.data).material()) : true;
            }
        } else {
            return false;
        }
    }

    public static record LineAward(int lineCount, int bonusTotal) {
    }
}
