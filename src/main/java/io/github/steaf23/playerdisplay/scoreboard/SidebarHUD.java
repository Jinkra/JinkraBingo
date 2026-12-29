package io.github.steaf23.playerdisplay.scoreboard;

import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import io.papermc.paper.scoreboard.numbers.NumberFormat;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.jetbrains.annotations.Nullable;

public class SidebarHUD {
    private final Set<UUID> subscribers;
    private final Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
    private final Objective sidebar;
    private final Component[] shownText = new Component[15];
    private final Component[] shownRight = new Component[15];
    private Component shownTitle;

    public SidebarHUD(Component initialTitle) {
        this.sidebar = this.board.registerNewObjective("info", Criteria.DUMMY, initialTitle);
        this.sidebar.setDisplaySlot(DisplaySlot.SIDEBAR);
        // 右侧默认的红色数字不显示
        this.sidebar.numberFormat(NumberFormat.blank());
        this.subscribers = new HashSet<>();

        for (int i = 0; i < 15; i++) {
            Team team = this.board.registerNewTeam("LINE_" + i);
            team.addEntry(this.getEntry(i));
            this.setText(i, null);
        }
    }

    public void clear() {
        for (int i = 0; i < 15; i++) {
            this.setText(i, null);
        }
    }

    /** 只发送有变化的行，免得每秒刷新时闪烁。 */
    public void setLines(List<Component> left, List<Component> right) {
        for (int i = 0; i < 15; i++) {
            Component text = i < left.size() ? left.get(i) : null;
            Component value = i < right.size() ? right.get(i) : null;
            if (!Objects.equals(text, this.shownText[i])) {
                this.setText(i, text);
            }

            if (text != null && !Objects.equals(value, this.shownRight[i])) {
                this.sidebar.getScore(this.getEntry(i)).numberFormat(value == null ? NumberFormat.blank() : NumberFormat.fixed(value));
                this.shownRight[i] = value;
            }
        }
    }

    public void applyToPlayer(Player player) {
        this.subscribers.add(player.getUniqueId());
        player.setScoreboard(this.board);
    }

    public void removeFromPlayer(Player player) {
        this.subscribers.remove(player.getUniqueId());
        // 已经换成别的计分板时不要动它
        if (player.getScoreboard() == this.board) {
            player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
        }
    }

    public void setTitle(Component title) {
        if (!title.equals(this.shownTitle)) {
            this.sidebar.displayName(title);
            this.shownTitle = title;
        }
    }

    public void setText(int lineNumber, @Nullable Component text) {
        if (lineNumber >= 0 && lineNumber <= 14) {
            Team team = this.board.getTeam("LINE_" + lineNumber);
            team.prefix(text);
            this.shownText[lineNumber] = text;
            if (text == null) {
                this.board.resetScores(this.getEntry(lineNumber));
                this.shownRight[lineNumber] = null;
            } else {
                this.sidebar.getScore(this.getEntry(lineNumber)).setScore(0);
            }
        } else {
            ConsoleMessenger.warn("Line index " + lineNumber + " out of range for text display (use 0-14)");
        }
    }

    public boolean isAppliedToPlayer(Player player) {
        return this.subscribers.contains(player.getUniqueId());
    }

    public void removeAll() {
        for (UUID sub : List.copyOf(this.subscribers)) {
            Player player = Bukkit.getPlayer(sub);
            if (player != null) {
                this.removeFromPlayer(player);
            }
        }

        this.subscribers.clear();
    }

    private String getEntry(int lineNumber) {
        return lineNumber >= 0 && lineNumber <= 14 ? ChatColor.values()[lineNumber].toString() : "";
    }
}
