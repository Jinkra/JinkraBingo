package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.gameloop.phase.BingoGame;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.util.timer.GameTimer;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.Nullable;

/** 直播控制台首页。 */
public class SlattConsoleMenu extends SlattMenu {
    @Nullable
    private final BingoSession session;

    public SlattConsoleMenu(MenuBoard menuBoard, @Nullable BingoSession session) {
        super(menuBoard, "直播控制台", 5);
        this.session = session;
    }

    @Override
    protected void draw() {
        this.addItem(SlattUi.button(4, Material.CLOCK, "对局状态", this.status()));
        if (this.session != null) {
            Player last = SlattCamera.last(this.viewer);
            this.addAction(
                // 图标用上一位跟拍的选手，还没跟拍过就用自己的头像
                SlattUi.head(
                    10, last == null ? this.viewer : last, SlattUi.bold("队伍与跟拍", SlattUi.GOLD), SlattUi.text("各队成员的血量、位置", SlattUi.MUTED), SlattUi.text("传送过去，或看第一人称", SlattUi.MUTED), SlattUi.hint("点击打开")
                ),
                args -> new SlattTeamInfoMenu(this.getMenuBoard(), this.session).open(args.player())
            );
            this.addAction(
                SlattUi.button(12, Material.GOLDEN_HELMET, "实时排行", SlattUi.text("名次、分数、连线和任务进度", SlattUi.MUTED), SlattUi.hint("点击打开")),
                args -> new SlattRankingMenu(this.getMenuBoard(), this.session).open(args.player())
            );
            this.addAction(
                SlattUi.button(14, Material.SPYGLASS, "物品追踪", SlattUi.text("每个任务物品现在在谁身上", SlattUi.MUTED), SlattUi.hint("点击打开")),
                args -> new SlattItemTrackMenu(this.getMenuBoard(), this.session).open(args.player())
            );
            this.addAction(
                SlattUi.button(
                    16,
                    Material.SPECTRAL_ARROW,
                    "切到下一位选手",
                    SlattUi.field("上一位", last == null ? "无" : last.getName()),
                    SlattUi.text("左键传送过去，右键看第一人称", SlattUi.MUTED),
                    SlattUi.hint("点击切换")
                ),
                args -> {
                    Player player = (Player)args.player();
                    boolean firstPerson = args.clickType().isRightClick();
                    this.getMenuBoard().closeAll(player);
                    SlattCamera.next(player, this.session, firstPerson);
                }
            );
        }

        this.mode(28, Material.ENDER_EYE, GameMode.SPECTATOR, "旁观模式", "穿墙跟拍，不影响比赛");
        this.mode(30, Material.BRICKS, GameMode.CREATIVE, "创造模式", "自由飞行，搭建机位");
        this.mode(32, Material.IRON_SWORD, GameMode.SURVIVAL, "生存模式", "回到普通视角");
        boolean vision = this.viewer.hasPotionEffect(PotionEffectType.NIGHT_VISION);
        this.addAction(
            SlattUi.button(
                    34, Material.GOLDEN_CARROT, "夜视", SlattUi.field("现在", vision ? SlattUi.text("已开启", SlattUi.GOOD) : SlattUi.none("已关闭")), SlattUi.hint("点击切换")
                )
                .setGlowing(vision),
            args -> {
                if (vision) {
                    this.viewer.removePotionEffect(PotionEffectType.NIGHT_VISION);
                } else {
                    this.viewer.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, PotionEffect.INFINITE_DURATION, 0, false, false));
                }

                this.refresh();
            }
        );
        this.backButton(40);
    }

    private Component[] status() {
        BingoGame game = SlattStandings.game(this.session);
        if (game == null) {
            return new Component[]{SlattUi.text("当前没有进行中的对局", SlattUi.MUTED)};
        }

        List<Component> lore = new ArrayList<>();
        lore.add(SlattUi.field("时间", GameTimer.getTimeAsString(game.getGameTime())));
        lore.add(SlattUi.field("模式", game.getSettings().mode().asComponent().append(SlattUi.text(" " + game.getSettings().size().size + "x" + game.getSettings().size().size, SlattUi.TEXT))));
        List<BingoTeam> ranked = SlattStandings.ranked(this.session);

        for (BingoTeam team : ranked) {
            int rank = SlattStandings.rank(this.session, ranked, team);
            lore.add(
                Component.empty()
                    .append(SlattUi.bold(rank + " ", SlattUi.rankColor(rank)))
                    .append(SlattUi.teamName(team))
                    .append(Component.text("  ").append(SlattStandings.scoreText(this.session, team)))
            );
        }

        return lore.toArray(Component[]::new);
    }

    private void mode(int slot, Material icon, GameMode mode, String name, String description) {
        boolean active = this.viewer.getGameMode() == mode;
        this.addAction(
            SlattUi.button(slot, icon, name, SlattUi.text(description, SlattUi.MUTED), active ? SlattUi.text("✔ 正在使用", SlattUi.GOOD) : SlattUi.hint("点击切换"))
                .setGlowing(active),
            args -> {
                Player player = (Player)args.player();
                // 菜单开着时可能已被移出直播组
                if (!SlattBroadcasters.canBroadcast(player)) {
                    this.getMenuBoard().closeAll(player);
                    return;
                }

                player.setGameMode(mode);
                player.sendMessage(SlattUi.text("已切换为", SlattUi.MUTED).append(SlattUi.text(name, SlattUi.GOLD)));
                this.getMenuBoard().closeAll(player);
                if (mode == GameMode.SPECTATOR) {
                    SlattBroadcasterConsole.sendOpenHint(player);
                }
            }
        );
    }
}
