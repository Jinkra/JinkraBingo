package io.github.steaf23.bingoreloaded.gui.inventory;

import io.github.steaf23.bingoreloaded.settings.BingoGamemode;
import io.github.steaf23.bingoreloaded.data.BingoCardData;
import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.gameloop.phase.BingoGame;
import io.github.steaf23.bingoreloaded.settings.BingoSettings;
import io.github.steaf23.bingoreloaded.slatt.SlattMenu;
import io.github.steaf23.bingoreloaded.slatt.SlattStandings;
import io.github.steaf23.bingoreloaded.slatt.SlattUi;
import io.github.steaf23.bingoreloaded.util.timer.GameTimer;
import io.github.steaf23.playerdisplay.inventory.FilterType;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.PaginatedSelectionMenu;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import io.github.steaf23.playerdisplay.inventory.item.action.SpinBoxButtonAction;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.inventory.InventoryClickEvent;

/** 裁判改对局设置。 */
public class AdminBingoMenu extends SlattMenu {
    private static final int DURATION_MAX = 60;
    private static final int TEAMSIZE_MAX = 64;
    private static final int WIN_SCORE_MAX = 200;
    private final BingoSession session;

    public AdminBingoMenu(MenuBoard menuBoard, BingoSession session) {
        super(menuBoard, "对局设置", 5);
        this.session = session;
    }

    @Override
    protected void draw() {
        BingoSettings view = this.session.settingsBuilder.view();
        this.addItem(SlattUi.button(4, Material.COMPARATOR, "对局设置", this.status()));
        this.addAction(
            SlattUi.button(10, Material.MAP, "卡片", SlattUi.field("现在", view.card()), SlattUi.hint("点击更换")), args -> this.openCardPicker(args.player())
        );
        this.addAction(
            SlattUi.button(
                11,
                Material.ENCHANTED_BOOK,
                "游戏模式",
                SlattUi.field("现在", view.mode().asComponent()),
                SlattUi.field("大小", view.size().size + "x" + view.size().size),
                SlattUi.hint("点击修改")
            ),
            args -> new GamemodeOptionsMenu(this.getMenuBoard(), this.session).open(args.player())
        );
        this.addAction(
            SlattUi.button(12, Material.IRON_PICKAXE, "初始套件", SlattUi.field("现在", view.kit().getDisplayName()), SlattUi.hint("点击更换")),
            args -> new KitOptionsMenu(this.getMenuBoard(), this.session).open(args.player())
        );
        this.addAction(
            SlattUi.button(13, Material.POTION, "玩家效果", SlattUi.field("已开启", view.effects().size() + " 项"), SlattUi.hint("点击修改")),
            args -> new EffectOptionsMenu(this.getMenuBoard(), this.session.settingsBuilder).open(args.player())
        );
        this.addCountdownButton(view);
        this.addSpinBox(15, Material.COMPASS, "倒计时长度", view.countdownDuration() + " 分钟", "只在开启倒计时后有用", DURATION_MAX, view.countdownDuration(), value -> {
            this.session.settingsBuilder.countdownGameDuration(value);
        });
        this.addSpinBox(16, Material.ENDER_EYE, "每队人数上限", view.maxTeamSize() + " 人", "调小后，已选队的人要重新选队", TEAMSIZE_MAX, view.maxTeamSize(), value -> {
            this.session.settingsBuilder.maxTeamSize(value);
        });
        this.addGoalButton(view);
        this.addAction(
            SlattUi.button(32, Material.CHEST, "设置预设", SlattUi.text("保存或套用一整套设置", SlattUi.MUTED), SlattUi.hint("点击打开")),
            args -> new SettingsPresetMenu(this.getMenuBoard(), this.session.settingsBuilder).open(args.player())
        );
        this.backButton(40);
    }

    private Component[] status() {
        BingoGame game = SlattStandings.game(this.session);
        if (game == null) {
            return new Component[]{
                SlattUi.text("等待开始", SlattUi.GOLD),
                SlattUi.field("玩家", this.session.teamManager.getParticipantCount() + " 人"),
                SlattUi.text("改动开局时生效，之后每局都沿用", SlattUi.MUTED),
                SlattUi.text("重启后恢复成默认预设", SlattUi.MUTED)
            };
        } else {
            return new Component[]{
                SlattUi.text("对局进行中", SlattUi.GOOD),
                SlattUi.field("时间", GameTimer.getTimeAsString(game.getGameTime())),
                SlattUi.text("现在改的设置，下一局才生效", SlattUi.MUTED)
            };
        }
    }

    /** 获胜目标，按当前模式显示对应的那一项。 */
    private void addGoalButton(BingoSettings view) {
        switch (view.mode()) {
            case REGULAR -> this.addSpinBox(30, Material.TARGET, "目标分数", view.winScore() + " 分", "先到这个分数的队伍获胜", WIN_SCORE_MAX, view.winScore(), value -> {
                this.session.settingsBuilder.winScore(value);
            });
            case LINE -> this.addSpinBox(
                30, Material.TARGET, "连线数", view.effectiveLineGoal() + " 条", "先连成这么多条线的队伍获胜", view.size().size * 2 + 2, view.effectiveLineGoal(), value -> {
                    this.session.settingsBuilder.lineGoal(value);
                }
            );
            case COMPLETE -> this.addSpinBox(
                30, Material.TARGET, "获胜目标", "完成 " + view.completeGoal() + " 项", "先完成这么多项的队伍获胜", view.size().fullCardSize, view.completeGoal(), value -> {
                    this.session.settingsBuilder.completeGoal(value);
                }
            );
            case HOTSWAP -> this.addSpinBox(30, Material.TARGET, "获胜目标", "完成 " + view.hotswapGoal() + " 项", "先完成这么多项的队伍获胜", 64, view.hotswapGoal(), value -> {
                this.session.settingsBuilder.hotswapGoal(value);
            });
            case LOCKOUT -> this.addItem(SlattUi.button(30, Material.TARGET, "获胜目标", SlattUi.text("封锁模式比谁抢得多，不用设置", SlattUi.MUTED)));
        }
    }

    private void addCountdownButton(BingoSettings view) {
        String name;
        String description;
        switch (view.countdownType()) {
            case DURATION -> {
                name = "限时，时间到比高低";
                // 只有轮换模式会忽略目标，其他模式随时能提前赢
                description = view.mode() == BingoGamemode.HOTSWAP ? "时间到比完成数，不看获胜目标" : "时间到比高低，先达到目标也会赢";
            }
            case TIME_LIMIT -> {
                name = "限时，也能提前赢";
                description = "达到目标就赢，时间到也会结束";
            }
            default -> {
                name = "不限时";
                description = "达到目标为止";
            }
        }

        this.addAction(
            SlattUi.button(14, Material.RECOVERY_COMPASS, "倒计时", SlattUi.field("现在", name), SlattUi.text(description, SlattUi.MUTED), SlattUi.hint("点击切换"))
                .setMaterial(view.useCountdown() ? Material.CLOCK : Material.LIGHT_GRAY_DYE),
            args -> {
                BingoSettings.CountdownType[] types = BingoSettings.CountdownType.values();
                this.session.settingsBuilder.countdownType(types[(view.countdownType().ordinal() + 1) % types.length]);
                this.refresh();
            }
        );
    }

    private void addSpinBox(
        int slot, Material icon, String name, String value, String note, int max, int current, java.util.function.Consumer<Integer> onChange
    ) {
        this.addAction(
            SlattUi.button(slot, icon, name, SlattUi.field("现在", value), SlattUi.text(note, SlattUi.MUTED)), new SpinBoxButtonAction(1, max, current, changed -> {
                onChange.accept(changed);
                this.refresh();
            })
        );
    }

    private void openCardPicker(HumanEntity player) {
        BingoCardData cardsData = new BingoCardData();
        List<ItemTemplate> cards = new ArrayList<>();

        for (String cardName : cardsData.getCardNames()) {
            cards.add(
                new ItemTemplate(
                    Material.PAPER,
                    SlattUi.bold(cardName, SlattUi.GOLD),
                    BingoMessage.LIST_COUNT.asPhrase(Component.text(cardsData.getListNames(cardName).size()).color(SlattUi.TEXT)),
                    SlattUi.hint("点击使用")
                )
            );
        }

        new PaginatedSelectionMenu(this.getMenuBoard(), Component.text("选择卡片"), cards, FilterType.DISPLAY_NAME) {
            @Override
            public void onOptionClickedDelegate(InventoryClickEvent event, ItemTemplate clickedOption, HumanEntity clicker) {
                String name = clickedOption.getPlainTextName();
                if (!name.isEmpty()) {
                    AdminBingoMenu.this.session.settingsBuilder.card(name);
                }

                this.close(clicker);
            }
        }.open(player);
    }
}
