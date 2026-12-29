package io.github.steaf23.bingoreloaded.slatt;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;

/** 画 128×128 的地图卡：上面是任务格子，下面一条是各队进度。只管画，不依赖服务端，方便离线出图检查。 */
public final class SlattCardPainter {
    public static final int SIZE = 128;
    private static final int STRIP_TOP = 116;
    private static final int TIMER_STEPS = 8;
    private static final Color BACKGROUND = new Color(0x16161A);
    private static final Color CELL = new Color(0x57575F);
    private static final Color CELL_VOID = new Color(0x26262B);
    private static final Color SHADOW = new Color(0x101014);
    private static final Color WHITE = new Color(0xFFFFFF);
    private static final Color GOLD = new Color(0xFFAA00);
    private static final Color GRAY = new Color(0x7A7A82);
    /** 3×5 的数字，每行三位。 */
    private static final int[][] DIGITS = {
        {7, 5, 5, 5, 7}, {2, 6, 2, 2, 7}, {7, 1, 7, 4, 7}, {7, 1, 7, 1, 7}, {5, 5, 7, 1, 1}, {7, 4, 7, 1, 7}, {7, 4, 7, 5, 7}, {7, 1, 1, 1, 1}, {7, 5, 7, 5, 7}, {7, 5, 7, 1, 7}
    };
    private static final int[] MINUS = {0, 0, 7, 0, 0};
    private static final String[] CHECK = {"......#", ".....##", "#...##.", "##.##..", ".###...", "..#...."};
    private static final String[] CROSS = {"#...#", "##.##", ".###.", "##.##", "#...#"};
    private static final String[] UNKNOWN = {".###.", "#...#", "...#.", "..#..", ".....", "..#.."};

    public enum State {
        OPEN,
        /** 自己队完成的。 */
        DONE,
        /** 被别的队抢走的。 */
        TAKEN,
        LOST,
        VOIDED
    }

    public enum Frame {
        NONE(null),
        /** 已经连成线。 */
        LINE(new Color(0xFFFFFF)),
        /** 完成这一格就能连成线。 */
        KEY(new Color(0xFFAA00)),
        LOST(new Color(0xFF0000));

        private final Color color;

        Frame(Color color) {
            this.color = color;
        }
    }

    /**
     * icon 为空时画问号；teamColor 是完成这一格的队伍颜色；timer 是剩余时间，0 到 8，-1 表示没有计时。
     */
    public record Cell(BufferedImage icon, BufferedImage badge, State state, int teamColor, int amount, Frame frame, int timer) {
    }

    /** 下方一支队伍的进度。pips 大于 0 时画小格子，表示最接近的那条线完成了几格。 */
    public record Team(int color, String number, int pipsDone, int pips, boolean own, boolean out) {
    }

    /** 一张卡的全部内容，内容相同就不用重画。加赛时 deathMatch 是要抢的物品。 */
    public record Model(List<Cell> cells, int columns, List<Team> teams, boolean isDeathMatch, BufferedImage deathMatch) {
    }

    private SlattCardPainter() {
    }

    /** 把剩余时间的比例换成进度条的格数。 */
    public static int timerSteps(float left) {
        return left < 0.0F ? -1 : (int)Math.ceil(Math.min(1.0F, left) * TIMER_STEPS);
    }

    public static BufferedImage paint(Model model) {
        BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setColor(BACKGROUND);
        g.fillRect(0, 0, SIZE, SIZE);
        if (model.isDeathMatch()) {
            paintDeathMatch(g, model.deathMatch());
        } else {
            int columns = model.columns();
            int pitch = 115 / columns;
            int margin = (SIZE - pitch * columns + 1) / 2;

            for (int i = 0; i < Math.min(model.cells().size(), columns * columns); i++) {
                paintCell(g, model.cells().get(i), margin + i % columns * pitch, 1 + i / columns * pitch, pitch - 1);
            }
        }

        paintTeams(g, model.teams());
        g.dispose();
        return image;
    }

    private static void paintDeathMatch(Graphics2D g, BufferedImage icon) {
        roundRect(g, GOLD, 18, 9, 92);
        roundRect(g, CELL, 21, 12, 86);
        paintIcon(g, icon, 21, 12, 86, icon != null && icon.getWidth() <= 16 ? 5.0F : 3.0F);
    }

    private static void paintCell(Graphics2D g, Cell cell, int x, int y, int size) {
        Color fill = switch (cell.state()) {
            case OPEN, LOST -> CELL;
            case DONE, TAKEN -> vivid(cell.teamColor());
            case VOIDED -> CELL_VOID;
        };
        roundRect(g, fill, x, y, size);
        if (cell.frame() != Frame.NONE) {
            roundRect(g, cell.frame().color, x, y, size);
            g.setColor(fill);
            g.fillRect(x + 2, y + 2, size - 4, size - 4);
        }

        if (cell.state() != State.VOIDED) {
            // 3x3 的格子大，图标跟着放大
            paintIcon(g, cell.icon(), x, y, size, size <= 32 ? 1.0F : cell.icon() != null && cell.icon().getWidth() <= 16 ? 2.0F : 1.5F);
            if (cell.badge() != null) {
                g.drawImage(cell.badge(), x - 1, y + size - 13, null);
            }
        }

        if (cell.amount() > 1 && (cell.state() == State.OPEN || cell.state() == State.LOST)) {
            number(g, cell.amount(), x + size - 2, y + size - 7);
        }

        switch (cell.state()) {
            case DONE -> mark(g, CHECK, WHITE, x + size - 9, y + size - 8);
            case LOST -> mark(g, CROSS, new Color(0xFF5555), x + size - 7, y + 2);
            case VOIDED -> mark(g, CROSS, GRAY, x + size / 2 - 2, y + size / 2 - 2);
            default -> {
            }
        }

        // 时间还多的格子不画，免得满屏都是进度条
        if (cell.timer() >= 0 && (cell.state() != State.OPEN || cell.timer() <= TIMER_STEPS / 2)) {
            paintTimer(g, cell, x + 2, y + 1, size - 4);
        }
    }

    /** 格子顶上的倒计时：等着换新任务是青色，快过期的先金色再红色。 */
    private static void paintTimer(Graphics2D g, Cell cell, int x, int y, int width) {
        Color color;
        if (cell.state() != State.OPEN) {
            color = new Color(0x55FFFF);
        } else {
            color = cell.timer() > TIMER_STEPS / 4 ? GOLD : new Color(0xFF3333);
        }

        g.setColor(SHADOW);
        g.fillRect(x - 1, y - 1, width + 2, 4);
        g.setColor(color);
        g.fillRect(x, y, Math.round((float)width * cell.timer() / TIMER_STEPS), 2);
    }

    private static void paintIcon(Graphics2D g, BufferedImage icon, int x, int y, int size, float scale) {
        if (icon == null) {
            mark(g, UNKNOWN, WHITE, x + size / 2 - 2, y + size / 2 - 3);
            return;
        }

        int width = Math.round(icon.getWidth() * scale);
        int height = Math.round(icon.getHeight() * scale);
        g.setRenderingHint(
            RenderingHints.KEY_INTERPOLATION, scale == 1.5F ? RenderingHints.VALUE_INTERPOLATION_BILINEAR : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
        );
        g.drawImage(icon, x + (size - width) / 2, y + (size - height) / 2, width, height, null);
    }

    /** 每队一段：队色竖条，加数字或连线进度。自己的队底色更亮，被淘汰的变灰。 */
    private static void paintTeams(Graphics2D g, List<Team> teams) {
        if (teams.isEmpty()) {
            return;
        }

        int width = SIZE / teams.size();

        for (int i = 0; i < teams.size(); i++) {
            Team team = teams.get(i);
            int x = i * width;
            if (team.own()) {
                g.setColor(CELL);
                g.fillRect(x, STRIP_TOP, width - 1, SIZE - STRIP_TOP);
            }

            int content = 6 + (team.number().isEmpty() ? 0 : team.number().length() * 8) + team.pips() * 3;
            int at = x + Math.max(1, (width - content) / 2);
            Color color = team.out() ? GRAY : vivid(team.color());
            g.setColor(color);
            g.fillRect(at, STRIP_TOP + 1, 4, 10);
            at += 6;

            for (char c : team.number().toCharArray()) {
                bigDigit(g, c == '-' ? MINUS : DIGITS[c - '0'], team.out() ? GRAY : WHITE, at);
                at += 8;
            }

            for (int pip = 0; pip < team.pips(); pip++) {
                g.setColor(pip < team.pipsDone() ? color : team.own() ? SHADOW : CELL);
                g.fillRect(at, STRIP_TOP + 3, 2, 6);
                at += 3;
            }
        }
    }

    private static void bigDigit(Graphics2D g, int[] digit, Color color, int x) {
        g.setColor(color);

        for (int row = 0; row < 5; row++) {
            for (int bit = 0; bit < 3; bit++) {
                if ((digit[row] >> 2 - bit & 1) == 1) {
                    g.fillRect(x + bit * 2, STRIP_TOP + 1 + row * 2, 2, 2);
                }
            }
        }
    }

    /** 地图只有固定的几十种颜色，浅红会被换成橙色，所以先调鲜艳。 */
    private static Color vivid(int rgb) {
        float[] hsb = Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null);
        return hsb[1] < 0.2F ? new Color(rgb) : Color.getHSBColor(hsb[0], 1.0F, hsb[2]);
    }

    private static void roundRect(Graphics2D g, Color color, int x, int y, int size) {
        g.setColor(color);
        g.fillRect(x + 1, y, size - 2, size);
        g.fillRect(x, y + 1, size, size - 2);
    }

    /** 带深色描边的小图案，在任何底色上都看得清。 */
    private static void mark(Graphics2D g, String[] pattern, Color color, int x, int y) {
        for (int pass = 0; pass < 2; pass++) {
            g.setColor(pass == 0 ? SHADOW : color);

            for (int row = 0; row < pattern.length; row++) {
                for (int column = 0; column < pattern[row].length(); column++) {
                    if (pattern[row].charAt(column) == '#') {
                        if (pass == 0) {
                            g.fillRect(x + column - 1, y + row - 1, 3, 3);
                        } else {
                            g.fillRect(x + column, y + row, 1, 1);
                        }
                    }
                }
            }
        }
    }

    private static void number(Graphics2D g, int amount, int right, int y) {
        String text = Integer.toString(amount);
        String[] pattern = {"", "", "", "", ""};

        for (int i = 0; i < text.length(); i++) {
            int[] digit = DIGITS[text.charAt(i) - '0'];

            for (int row = 0; row < 5; row++) {
                for (int bit = 2; bit >= 0; bit--) {
                    pattern[row] += (digit[row] >> bit & 1) == 1 ? "#" : ".";
                }

                pattern[row] += ".";
            }
        }

        mark(g, pattern, WHITE, right - text.length() * 4, y);
    }
}
