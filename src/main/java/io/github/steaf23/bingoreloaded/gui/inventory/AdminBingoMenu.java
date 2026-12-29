package io.github.steaf23.bingoreloaded.gui.inventory;

import io.github.steaf23.bingoreloaded.data.BingoCardData;
import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.settings.BingoSettings;
import io.github.steaf23.bingoreloaded.slatt.SlattBroadcasterMenu;
import io.github.steaf23.playerdisplay.inventory.BasicMenu;
import io.github.steaf23.playerdisplay.inventory.FilterType;
import io.github.steaf23.playerdisplay.inventory.Menu;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.PaginatedSelectionMenu;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import io.github.steaf23.playerdisplay.inventory.item.action.ComboBoxButtonAction;
import io.github.steaf23.playerdisplay.inventory.item.action.MenuAction;
import io.github.steaf23.playerdisplay.inventory.item.action.SpinBoxButtonAction;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.inventory.InventoryClickEvent;

public class AdminBingoMenu extends BasicMenu {
    private final BingoSession session;
    private static final int DURATION_MAX = 60;
    private static final int TEAMSIZE_MAX = 64;
    private static final Component COUNTDOWN_INPUT_LORE = Menu.inputButtonText(Component.text("点击")).append((Component)Component.text("切换计时类型"));
    private static final ItemTemplate START = new ItemTemplate(6, 0, Material.LIME_CONCRETE, BasicMenu.applyTitleFormat(BingoMessage.OPTIONS_START.asPhrase()));
    private static final ItemTemplate END = new ItemTemplate(6, 0, Material.RED_CONCRETE, BasicMenu.applyTitleFormat(BingoMessage.OPTIONS_END.asPhrase()));
    private static final ItemTemplate JOIN = new ItemTemplate(
        2, 0, Material.WHITE_GLAZED_TERRACOTTA, BasicMenu.applyTitleFormat(BingoMessage.OPTIONS_TEAM.asPhrase())
    );
    private static final ItemTemplate CARD = new ItemTemplate(1, 2, Material.MAP, BasicMenu.applyTitleFormat(BingoMessage.OPTIONS_CARD.asPhrase()));
    private static final ItemTemplate KIT = new ItemTemplate(3, 2, Material.LEATHER_HELMET, BasicMenu.applyTitleFormat(BingoMessage.OPTIONS_KIT.asPhrase()));
    private static final ItemTemplate MODE = new ItemTemplate(
        1, 4, Material.ENCHANTED_BOOK, BasicMenu.applyTitleFormat(BingoMessage.OPTIONS_GAMEMODE.asPhrase())
    );
    private static final ItemTemplate EFFECTS = new ItemTemplate(3, 4, Material.POTION, BasicMenu.applyTitleFormat(BingoMessage.OPTIONS_EFFECTS.asPhrase()));
    private static final ItemTemplate COUNTDOWN_TYPE_DISABLED = new ItemTemplate(
            5, 2, Material.COMPASS, BasicMenu.applyTitleFormat("关闭倒计时"), Component.text("不使用计时器限制游戏时长。")
        )
        .addDescription("input", 10, COUNTDOWN_INPUT_LORE);
    private static final ItemTemplate COUNTDOWN_TYPE_DURATION = new ItemTemplate(
            5,
            2,
            Material.CLOCK,
            BasicMenu.applyTitleFormat("倒计时结束"),
            Component.text("启用倒计时。"),
            Component.text("计时结束后游戏结束，"),
            Component.text("轮换模式和完全模式将不再使用目标条件。")
        )
        .addDescription("input", 10, COUNTDOWN_INPUT_LORE);
    private static final ItemTemplate COUNTDOWN_TYPE_LIMIT = new ItemTemplate(
            5,
            2,
            Material.RECOVERY_COMPASS,
            BasicMenu.applyTitleFormat("倒计时限制"),
            Component.text("启用倒计时。"),
            Component.text("所有胜利目标仍然有效，"),
            Component.text("但计时结束后游戏会结束。")
        )
        .addDescription("input", 10, COUNTDOWN_INPUT_LORE);
    private static final ItemTemplate DURATION = new ItemTemplate(5, 4, Material.RECOVERY_COMPASS, BasicMenu.applyTitleFormat("游戏时长"));
    private static final ItemTemplate TEAM_SIZE = new ItemTemplate(7, 2, Material.ENDER_EYE, BasicMenu.applyTitleFormat("队伍人数上限"));
    private static final ItemTemplate BROADCASTERS = new ItemTemplate(
        7,
        0,
        Material.RECOVERY_COMPASS,
        ((TextComponent)Component.text("直播成员管理").color(NamedTextColor.LIGHT_PURPLE)).decorate(TextDecoration.BOLD),
        Component.text("添加/移除直播成员").color(NamedTextColor.GRAY),
        Component.text("直播成员旁观比赛，不参与计分").color(NamedTextColor.DARK_GRAY)
    );
    private static final ItemTemplate PRESETS = new ItemTemplate(7, 4, Material.CHEST_MINECART, BasicMenu.applyTitleFormat("设置预设"));

    public AdminBingoMenu(MenuBoard menuBoard, BingoSession session) {
        super(menuBoard, BingoMessage.OPTIONS_TITLE.asPhrase(), 6);
        this.session = session;
    }

    @Override
    public void beforeOpening(HumanEntity player) {
        super.beforeOpening(player);
        BingoSettings view = this.session.settingsBuilder.view();
        this.addAction(JOIN, arguments -> {
            TeamSelectionMenu selectionMenu = new TeamSelectionMenu(this.getMenuBoard(), this.session);
            selectionMenu.open(arguments.player());
        });
        this.addAction(KIT, arguments -> new KitOptionsMenu(this.getMenuBoard(), this.session).open(arguments.player()));
        this.addAction(MODE, arguments -> new GamemodeOptionsMenu(this.getMenuBoard(), this.session).open(arguments.player()));
        this.addAction(CARD, this::openCardPicker);
        this.addAction(EFFECTS, arguments -> new EffectOptionsMenu(this.getMenuBoard(), this.session.settingsBuilder).open(arguments.player()));
        this.addAction(PRESETS, arguments -> new SettingsPresetMenu(this.getMenuBoard(), this.session.settingsBuilder).open(arguments.player()));
        this.addAction(BROADCASTERS, arguments -> new SlattBroadcasterMenu(this.getMenuBoard(), this.session).open(arguments.player()));
        ItemTemplate teamSizeItem = TEAM_SIZE.copy();
        int maxTeamSize = view.maxTeamSize();
        this.updateTeamSizeLore(teamSizeItem, maxTeamSize);
        teamSizeItem.setAction(new SpinBoxButtonAction(1, 64, maxTeamSize, value -> {
            this.session.settingsBuilder.maxTeamSize(value);
            this.updateTeamSizeLore(teamSizeItem, value);
        }));
        ItemTemplate durationItem = DURATION.copy();
        int duration = view.countdownDuration();
        this.updateDurationLore(durationItem, duration);
        durationItem.setAction(new SpinBoxButtonAction(1, 60, duration, value -> {
            this.session.settingsBuilder.countdownGameDuration(value);
            this.updateDurationLore(durationItem, value);
        }));
        ItemTemplate countdownItem = new ComboBoxButtonAction.Builder("DISABLED", COUNTDOWN_TYPE_DISABLED.copy())
            .addOption("DURATION", COUNTDOWN_TYPE_DURATION.copy())
            .addOption("TIME_LIMIT", COUNTDOWN_TYPE_LIMIT.copy())
            .setCallback(value -> this.session.settingsBuilder.countdownType(BingoSettings.CountdownType.valueOf(value)))
            .buildItem(COUNTDOWN_TYPE_DISABLED.getSlot(), view.countdownType().name());
        this.addItems(new ItemTemplate[]{teamSizeItem, durationItem, countdownItem});
        ItemTemplate centerButton = new ComboBoxButtonAction.Builder("start", START.copy()).addOption("end", END.copy()).setCallback(value -> {
            if (value.equals("start")) {
                this.session.startGame();
            } else if (value.equals("end")) {
                this.session.endGame();
            }
        }).buildItem(ItemTemplate.slotFromXY(6, 0), this.session.isRunning() ? "end" : "start");
        this.addItem(centerButton);
    }

    private void openCardPicker(MenuAction.ActionArguments arguments) {
        HumanEntity player = arguments.player();
        BingoCardData cardsData = new BingoCardData();
        List<ItemTemplate> cards = new ArrayList<>();

        for (String cardName : cardsData.getCardNames()) {
            cards.add(
                new ItemTemplate(
                    Material.PAPER,
                    Component.text(cardName),
                    BingoMessage.LIST_COUNT.asPhrase(Component.text(cardsData.getListNames(cardName).size()).color(NamedTextColor.DARK_PURPLE))
                )
            );
        }

        BasicMenu cardPicker = new PaginatedSelectionMenu(this.getMenuBoard(), Component.text("选择卡片"), cards, FilterType.DISPLAY_NAME) {
            @Override
            public void onOptionClickedDelegate(InventoryClickEvent event, ItemTemplate clickedOption, HumanEntity player) {
                String name = clickedOption.getPlainTextName();
                if (!name.isEmpty()) {
                    AdminBingoMenu.this.cardSelected(name);
                }

                this.close(player);
            }
        };
        cardPicker.open(player);
    }

    private void cardSelected(String cardName) {
        if (cardName != null) {
            this.session.settingsBuilder.card(cardName);
        }
    }

    private void updateDurationLore(ItemTemplate item, int duration) {
        item.setLore(
            Component.text("游戏时长：" + duration + " 分钟").color(NamedTextColor.DARK_PURPLE), Component.text("用于倒计时模式的宾果游戏").color(NamedTextColor.DARK_PURPLE)
        );
    }

    private void updateTeamSizeLore(ItemTemplate item, int value) {
        item.setLore(
            Component.text("（修改此设置后，当前已加入的").color(NamedTextColor.GRAY),
            Component.text("玩家将被移出队伍！）").color(NamedTextColor.GRAY),
            Component.text("队伍人数上限：" + value + " 人").color(NamedTextColor.DARK_PURPLE)
        );
    }
}
