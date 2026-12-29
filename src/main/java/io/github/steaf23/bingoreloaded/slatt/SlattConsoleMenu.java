package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.playerdisplay.inventory.BasicMenu;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

public class SlattConsoleMenu extends BasicMenu {
    private final BingoSession session;

    public SlattConsoleMenu(MenuBoard menuBoard, @Nullable BingoSession session) {
        super(menuBoard, Component.text("SLATT·Bingo 直播控制台"), 3);
        this.session = session;
        this.build();
    }

    private void build() {
        if (this.session == null) {
            this.addItem(
                new ItemTemplate(
                    13, Material.BARRIER, Component.text("当前没有进行中的对局").color(NamedTextColor.RED), Component.text("等对局开始后再打开控制台").color(NamedTextColor.GRAY)
                )
            );
            this.addGamemodeButtons();
        } else {
            this.addAction(
                new ItemTemplate(
                    10,
                    Material.WHITE_BANNER,
                    ((TextComponent)Component.text("队伍信息与快捷传送").color(NamedTextColor.AQUA)).decorate(TextDecoration.BOLD),
                    Component.text("查看各队成员，点击传送").color(NamedTextColor.GRAY)
                ),
                args -> new SlattTeamInfoMenu(this.getMenuBoard(), this.session).open(args.player())
            );
            this.addAction(
                new ItemTemplate(
                    12,
                    Material.GOLDEN_HELMET,
                    ((TextComponent)Component.text("实时排行").color(NamedTextColor.GOLD)).decorate(TextDecoration.BOLD),
                    Component.text("各队当前分数排名").color(NamedTextColor.GRAY)
                ),
                args -> new SlattRankingMenu(this.getMenuBoard(), this.session).open(args.player())
            );
            this.addAction(
                new ItemTemplate(
                    14,
                    Material.CHEST,
                    ((TextComponent)Component.text("任务物品追踪").color(NamedTextColor.YELLOW)).decorate(TextDecoration.BOLD),
                    Component.text("每个任务物品现在在谁身上").color(NamedTextColor.GRAY)
                ),
                args -> new SlattItemTrackMenu(this.getMenuBoard(), this.session).open(args.player())
            );
            this.addGamemodeButtons();
        }
    }

    private void addGamemodeButtons() {
        this.addAction(
            new ItemTemplate(
                20, Material.ENDER_EYE, Component.text("切换为旁观模式").color(NamedTextColor.LIGHT_PURPLE), Component.text("穿墙跟拍，不影响比赛").color(NamedTextColor.GRAY)
            ),
            args -> {
                if (args.player() instanceof Player p) {
                    this.setMode(p, GameMode.SPECTATOR);
                }
            }
        );
        this.addAction(
            new ItemTemplate(
                22, Material.BRICKS, Component.text("切换为创造模式").color(NamedTextColor.LIGHT_PURPLE), Component.text("自由飞行与搭建机位").color(NamedTextColor.GRAY)
            ),
            args -> {
                if (args.player() instanceof Player p) {
                    this.setMode(p, GameMode.CREATIVE);
                }
            }
        );
        this.addAction(
            new ItemTemplate(
                24, Material.IRON_SWORD, Component.text("切换为生存模式").color(NamedTextColor.LIGHT_PURPLE), Component.text("回到普通视角").color(NamedTextColor.GRAY)
            ),
            args -> {
                if (args.player() instanceof Player p) {
                    this.setMode(p, GameMode.SURVIVAL);
                }
            }
        );
    }

    private void setMode(Player player, GameMode mode) {
        player.setGameMode(mode);

        player.sendMessage(((TextComponent)Component.text("已切换为 ").color(NamedTextColor.GRAY)).append(Component.text(switch (mode) {
            case SPECTATOR -> "旁观模式";
            case CREATIVE -> "创造模式";
            default -> "生存模式";
        }).color(NamedTextColor.LIGHT_PURPLE)));
        this.close(player);
    }
}
