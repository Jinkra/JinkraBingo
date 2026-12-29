package io.github.steaf23.bingoreloaded.gui.inventory;

import io.github.steaf23.bingoreloaded.cards.CardSize;
import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.settings.BingoGamemode;
import io.github.steaf23.bingoreloaded.settings.BingoSettings;
import io.github.steaf23.bingoreloaded.settings.BingoSettingsBuilder;
import io.github.steaf23.bingoreloaded.slatt.SlattMenu;
import io.github.steaf23.bingoreloaded.slatt.SlattUi;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import io.github.steaf23.playerdisplay.inventory.item.action.SpinBoxButtonAction;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;

/** 游戏模式：上排选模式，下排是当前模式能调的选项。 */
public class GamemodeOptionsMenu extends SlattMenu {
    private final BingoSettingsBuilder settings;

    public GamemodeOptionsMenu(MenuBoard menuBoard, BingoSession session) {
        super(menuBoard, "游戏模式", 5);
        this.settings = session.settingsBuilder;
    }

    @Override
    protected void draw() {
        BingoSettings view = this.settings.view();
        this.addMode(
            9,
            Material.LIME_CONCRETE,
            BingoGamemode.REGULAR,
            SlattUi.text("完成任务得 1 分，丢了扣 1 分", SlattUi.TEXT),
            SlattUi.text("连线按先后加 5、4、3、1 分", SlattUi.TEXT),
            SlattUi.text("先到 " + view.winScore() + " 分获胜", SlattUi.TEXT)
        );
        this.addMode(
            11,
            Material.YELLOW_CONCRETE,
            BingoGamemode.LINE,
            SlattUi.text((view.effectiveLineGoal() == 1 ? "先连成一条线" : "先连成 " + view.effectiveLineGoal() + " 条线") + "的队伍获胜", SlattUi.TEXT),
            SlattUi.text("横、竖、斜都算，完成后丢了也没关系", SlattUi.TEXT)
        );
        this.addMode(13, Material.PURPLE_CONCRETE, BingoGamemode.LOCKOUT, BingoMessage.INFO_LOCKOUT_DESC.asMultiline());
        this.addMode(15, Material.LIGHT_BLUE_CONCRETE, BingoGamemode.COMPLETE, BingoMessage.INFO_COMPLETE_DESC.asMultiline());
        this.addMode(17, Material.ORANGE_CONCRETE, BingoGamemode.HOTSWAP, BingoMessage.INFO_HOTSWAP_DESC_ANY.asMultiline(Component.text(view.hotswapGoal())));
        boolean big = view.size() == CardSize.X5;
        this.addAction(
            SlattUi.button(29, big ? Material.LEATHER : Material.RABBIT_HIDE, "卡片大小", SlattUi.field("现在", big ? "5x5" : "3x3"), SlattUi.hint("点击切换")), args -> {
                this.settings.cardSize(big ? CardSize.X3 : CardSize.X5);
                this.refresh();
            }
        );
        if (view.mode() == BingoGamemode.REGULAR) {
            this.addAction(
                SlattUi.button(31, Material.TARGET, "目标分数", SlattUi.field("现在", view.winScore() + " 分"), SlattUi.text("先到这个分数的队伍获胜", SlattUi.MUTED)),
                new SpinBoxButtonAction(1, 200, view.winScore(), value -> {
                    this.settings.winScore(value);
                    this.refresh();
                })
            );
        } else if (view.mode() == BingoGamemode.LINE) {
            this.addAction(
                SlattUi.button(31, Material.TARGET, "连线数", SlattUi.field("现在", view.effectiveLineGoal() + " 条"), SlattUi.text("先连成这么多条线的队伍获胜", SlattUi.MUTED)),
                new SpinBoxButtonAction(1, view.size().size * 2 + 2, view.effectiveLineGoal(), value -> {
                    this.settings.lineGoal(value);
                    this.refresh();
                })
            );
        } else if (view.mode() == BingoGamemode.COMPLETE) {
            this.addGoal(view.completeGoal(), view.size().fullCardSize, this.settings::completeGoal);
        } else if (view.mode() == BingoGamemode.HOTSWAP) {
            this.addGoal(view.hotswapGoal(), 64, this.settings::hotswapGoal);
            this.addToggle(33, Material.CLOCK, "任务自动过期", "没完成的任务过一段时间也会换掉", view.expireHotswapTasks(), this.settings::expireHotswapTasks);
        }

        if (view.mode() == BingoGamemode.REGULAR || view.mode() == BingoGamemode.LINE || view.mode() == BingoGamemode.COMPLETE) {
            this.addToggle(33, Material.GLOBE_BANNER_PATTERN, "各队卡片不同", "关闭时所有队伍用同一张卡", view.differentCardPerTeam(), this.settings::differentCardPerTeam);
        }

        this.backButton(40);
    }

    private void addMode(int slot, Material icon, BingoGamemode mode, Component... description) {
        boolean selected = this.settings.view().mode() == mode;
        ItemTemplate item = new ItemTemplate(slot, icon, mode.asComponent().decorate(TextDecoration.BOLD), description)
            .addDescription("status", 5, selected ? SlattUi.text("✔ 正在使用", SlattUi.GOOD) : SlattUi.hint("点击使用"))
            .setGlowing(selected);
        this.addAction(item, args -> {
            this.settings.mode(mode);
            this.refresh();
        });
    }

    private void addGoal(int current, int max, Consumer<Integer> onChange) {
        this.addAction(
            SlattUi.button(31, Material.TARGET, "获胜目标", SlattUi.field("现在", "完成 " + current + " 项"), SlattUi.text("先完成这么多项的队伍获胜", SlattUi.MUTED)),
            new SpinBoxButtonAction(1, max, current, value -> {
                onChange.accept(value);
                this.refresh();
            })
        );
    }

    private void addToggle(int slot, Material icon, String name, String description, boolean enabled, Consumer<Boolean> onChange) {
        this.addAction(
            SlattUi.button(
                    slot,
                    icon,
                    name,
                    SlattUi.text(description, SlattUi.MUTED),
                    SlattUi.field("现在", enabled ? SlattUi.text("已开启", SlattUi.GOOD) : SlattUi.none("已关闭")),
                    SlattUi.hint("点击切换")
                )
                .setGlowing(enabled),
            args -> {
                onChange.accept(!enabled);
                this.refresh();
            }
        );
    }
}
