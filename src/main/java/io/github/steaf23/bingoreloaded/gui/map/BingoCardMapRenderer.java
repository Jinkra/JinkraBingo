package io.github.steaf23.bingoreloaded.gui.map;

import java.util.Comparator;
import java.util.Arrays;
import io.github.steaf23.bingoreloaded.slatt.SlattTeams;
import io.github.steaf23.bingoreloaded.slatt.SlattStandings;
import io.github.steaf23.bingoreloaded.settings.BingoGamemode;
import io.github.steaf23.bingoreloaded.cards.hotswap.HotswapTaskHolder;
import io.github.steaf23.bingoreloaded.cards.BingoTaskCard;
import io.github.steaf23.bingoreloaded.cards.HotswapTaskCard;
import io.github.steaf23.bingoreloaded.gameloop.phase.BingoGame;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.cards.TaskCard;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.slatt.SlattCardPainter;
import io.github.steaf23.bingoreloaded.slatt.SlattScoring;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import io.github.steaf23.bingoreloaded.tasks.data.AdvancementTask;
import io.github.steaf23.bingoreloaded.tasks.data.StatisticTask;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry;
import org.apache.commons.compress.archivers.sevenz.SevenZFile;
import org.apache.commons.compress.utils.SeekableInMemoryByteChannel;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.map.MapCanvas;
import org.bukkit.map.MapRenderer;
import org.bukkit.map.MapView;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 手里的地图卡，一队共用一张，内容没变时不重画。不同模式显示的东西不一样：
 * 比分和连线标出连成的线、差一格的线；比分还标出丢失的物品；封锁和轮换按抢到的队伍上色；轮换有每格的倒计时；加赛时只显示要抢的物品。
 */
public class BingoCardMapRenderer extends MapRenderer {
    private static final Map<String, BufferedImage> ICONS = new HashMap<>();
    private static BufferedImage advancementIcon;
    private static BufferedImage statisticIcon;
    private final BingoGame game;
    private final BingoTeam team;
    private final TaskCard card;
    private MapView view;
    private MapCanvas lastCanvas;
    private SlattCardPainter.Model lastModel;

    public BingoCardMapRenderer(JavaPlugin plugin, BingoGame game, TaskCard card, BingoTeam team) {
        this.game = game;
        this.card = card;
        this.team = team;
        loadIcons(plugin);
    }

    /** 读取全部贴图，要一两秒；插件启动后先在后台读好，免得第一局开局卡顿。 */
    public static synchronized void loadIcons(JavaPlugin plugin) {
        if (!ICONS.isEmpty()) {
            return;
        }

        try (
            InputStream stream = plugin.getResource("taskimages.7z");
            SevenZFile zipped = new SevenZFile(new SeekableInMemoryByteChannel(stream.readAllBytes()))
        ) {
            for (SevenZArchiveEntry file = zipped.getNextEntry(); file != null; file = zipped.getNextEntry()) {
                String name = file.getName();
                if ((name.startsWith("items/") || name.startsWith("blocks/")) && name.endsWith(".png")) {
                    byte[] content = new byte[(int)file.getSize()];
                    int read = 0;

                    while (read < content.length) {
                        int count = zipped.read(content, read, content.length - read);
                        if (count < 0) {
                            break;
                        }

                        read += count;
                    }

                    ICONS.put(name.substring(name.indexOf('/') + 1, name.length() - 4), ImageIO.read(new ByteArrayInputStream(content)));
                }
            }

            advancementIcon = readImage(plugin, "maptextures/advancement_icon.png");
            statisticIcon = readImage(plugin, "maptextures/statistic_icon.png");
            ConsoleMessenger.log("Added all texture files: " + ICONS.size());
        } catch (IOException e) {
            ConsoleMessenger.error("SLATT: 读取地图卡贴图失败: " + e.getMessage());
        }
    }

    @Nullable
    private static BufferedImage readImage(JavaPlugin plugin, String path) throws IOException {
        try (InputStream stream = plugin.getResource(path)) {
            return stream == null ? null : ImageIO.read(stream);
        }
    }

    public static MapView createView(World world, MapRenderer renderer) {
        MapView view = Bukkit.createMap(world);
        view.getRenderers().forEach(view::removeRenderer);
        view.setTrackingPosition(false);
        // 不让服务端往上面画地形
        view.setLocked(true);
        view.addRenderer(renderer);
        return view;
    }

    /** 每张新地图都会在存档里多一个文件，所以整局只建一张。 */
    public MapView sharedView(World world) {
        if (this.view == null) {
            this.view = createView(world, this);
        }

        return this.view;
    }

    @Override
    public void render(@NotNull MapView mapView, @NotNull MapCanvas mapCanvas, @NotNull Player player) {
        SlattCardPainter.Model model = this.model();
        if (mapCanvas != this.lastCanvas || !model.equals(this.lastModel)) {
            this.lastCanvas = mapCanvas;
            this.lastModel = model;
            mapCanvas.drawImage(0, 0, SlattCardPainter.paint(model));
        }
    }

    private SlattCardPainter.Model model() {
        GameTask deathMatch = this.game.getDeathMatchTask();
        return new SlattCardPainter.Model(
            deathMatch == null ? this.cells() : List.of(), this.card.size.size, this.teams(), deathMatch != null, deathMatch == null ? null : icon(deathMatch)
        );
    }

    private static BufferedImage icon(GameTask task) {
        return ICONS.get(task.material.getKey().getKey());
    }

    private List<SlattCardPainter.Cell> cells() {
        List<GameTask> tasks = this.card.getTasks();
        List<HotswapTaskHolder> holders = this.card instanceof HotswapTaskCard hotswap ? hotswap.getTaskHolders() : List.of();
        SlattCardPainter.Frame[] frames = this.lineFrames(tasks);
        List<SlattCardPainter.Cell> cells = new ArrayList<>();

        for (int i = 0; i < tasks.size(); i++) {
            GameTask task = tasks.get(i);
            BufferedImage badge = task.data instanceof AdvancementTask ? advancementIcon : task.data instanceof StatisticTask ? statisticIcon : null;
            SlattCardPainter.State state = this.stateOf(tasks, i);
            cells.add(
                new SlattCardPainter.Cell(
                    icon(task),
                    badge,
                    state,
                    task.getCompletedTeam().map(t -> t.getColor().value()).orElse(0),
                    task.data.getRequiredAmount(),
                    state == SlattCardPainter.State.LOST ? SlattCardPainter.Frame.LOST : frames[i],
                    i < holders.size() ? SlattCardPainter.timerSteps(holders.get(i).getTimeLeft()) : -1
                )
            );
        }

        return cells;
    }

    /** 比分和连线模式：连成的线用白框，只差一格的线把那一格标成金色。 */
    private SlattCardPainter.Frame[] lineFrames(List<GameTask> tasks) {
        SlattCardPainter.Frame[] frames = new SlattCardPainter.Frame[tasks.size()];
        Arrays.fill(frames, SlattCardPainter.Frame.NONE);
        BingoGamemode mode = this.game.getSettings().mode();
        int columns = this.card.size.size;
        if (mode != BingoGamemode.REGULAR && mode != BingoGamemode.LINE || tasks.size() < this.card.size.fullCardSize) {
            return frames;
        }

        for (String line : SlattScoring.lineIds(columns)) {
            List<Integer> cells = SlattScoring.lineCells(line, columns);
            List<Integer> missing = cells.stream().filter(i -> !this.isOwned(tasks, i)).toList();
            if (missing.isEmpty()) {
                cells.forEach(i -> frames[i] = SlattCardPainter.Frame.LINE);
            } else if (missing.size() == 1) {
                frames[missing.getFirst()] = SlattCardPainter.Frame.KEY;
            }
        }

        return frames;
    }

    private boolean isOwned(List<GameTask> tasks, int index) {
        return this.stateOf(tasks, index) == SlattCardPainter.State.DONE;
    }

    private SlattCardPainter.State stateOf(List<GameTask> tasks, int index) {
        GameTask task = tasks.get(index);
        if (task.isVoided()) {
            return SlattCardPainter.State.VOIDED;
        } else if (!task.isCompleted()) {
            return SlattCardPainter.State.OPEN;
        } else if (!task.isCompletedBy(this.team)) {
            return SlattCardPainter.State.TAKEN;
        } else {
            boolean lost = this.game.getSettings().mode() == BingoGamemode.REGULAR && !this.game.getScoring().ownedBy(this.team, tasks, index);
            return lost ? SlattCardPainter.State.LOST : SlattCardPainter.State.DONE;
        }
    }

    /** 各队进度，按固定的队伍顺序排，不会跳来跳去。 */
    private List<SlattCardPainter.Team> teams() {
        BingoSession session = this.game.getSession();
        return SlattStandings.ranked(session)
            .stream()
            .limit(4L)
            .sorted(Comparator.comparingInt(t -> SlattTeams.indexOf(t.getIdentifier())))
            .map(t -> {
                BingoTaskCard lines = SlattStandings.lineCard(session, t);
                boolean own = t.equals(this.team);
                int color = t.getColor().value();
                if (lines == null) {
                    return new SlattCardPainter.Team(color, Integer.toString(SlattStandings.score(session, t)), 0, 0, own, t.outOfTheGame);
                }

                // 只要连一条线时，条数总是 0，不用写
                String count = this.game.getSettings().effectiveLineGoal() == 1 ? "" : Integer.toString(lines.countLines(t));
                return new SlattCardPainter.Team(color, count, lines.bestOpenLine(t), lines.size.size, own, t.outOfTheGame);
            })
            .toList();
    }
}
