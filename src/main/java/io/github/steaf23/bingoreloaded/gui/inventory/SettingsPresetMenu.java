package io.github.steaf23.bingoreloaded.gui.inventory;

import io.github.steaf23.bingoreloaded.data.BingoSettingsData;
import io.github.steaf23.bingoreloaded.settings.BingoSettings;
import io.github.steaf23.bingoreloaded.settings.BingoSettingsBuilder;
import io.github.steaf23.playerdisplay.inventory.BasicMenu;
import io.github.steaf23.playerdisplay.inventory.FilterType;
import io.github.steaf23.playerdisplay.inventory.Menu;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.PaginatedSelectionMenu;
import io.github.steaf23.playerdisplay.inventory.UserInputMenu;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.inventory.InventoryClickEvent;

public class SettingsPresetMenu extends PaginatedSelectionMenu {
    private final BingoSettingsBuilder settingsBuilder;
    private final BingoSettingsData settingsData = new BingoSettingsData();
    private static final ItemTemplate SAVE_PRESET = new ItemTemplate(
        51, Material.EMERALD, ((TextComponent)Component.text("把当前设置存为预设").color(NamedTextColor.GREEN)).decorate(TextDecoration.BOLD)
    );

    public SettingsPresetMenu(MenuBoard board, BingoSettingsBuilder settingsBuilder) {
        super(board, Component.text("设置预设"), new ArrayList<>(), FilterType.ITEM_KEY);
        this.settingsBuilder = settingsBuilder;
    }

    @Override
    public void onOptionClickedDelegate(InventoryClickEvent event, ItemTemplate clickedOption, HumanEntity player) {
        if (event.isLeftClick()) {
            BingoSettings preset = this.settingsData.getSettings(clickedOption.getCompareKey());
            if (preset != null) {
                this.settingsBuilder.fromOther(preset);
            }

            this.close(player);
        } else if (event.isRightClick()) {
            BasicMenu context = new BasicMenu(this.getMenuBoard(), clickedOption.getName(), 1);
            context.addAction(new ItemTemplate(0, Material.BARRIER, BasicMenu.applyTitleFormat("删除")), clickType -> {
                    this.settingsData.removeSettings(clickedOption.getCompareKey());
                    context.close(player);
                })
                .addAction(new ItemTemplate(1, Material.SHULKER_SHELL, BasicMenu.applyTitleFormat("复制一份")), clickType -> {
                    BingoSettings oldSettings = this.settingsData.getSettings(clickedOption.getCompareKey());
                    this.settingsData.saveSettings(clickedOption.getCompareKey() + "_copy", oldSettings);
                    context.close(player);
                })
                .addAction(new ItemTemplate(2, Material.NAME_TAG, BasicMenu.applyTitleFormat("重命名")), clickType -> {
                    BingoSettings oldSettings = this.settingsData.getSettings(clickedOption.getCompareKey());
                    this.settingsData.removeSettings(clickedOption.getCompareKey());
                    new UserInputMenu(this.getMenuBoard(), Component.text("预设名称"), input -> {
                        this.settingsData.saveSettings(input, oldSettings);
                        context.close(player);
                    }, clickedOption.getCompareKey()).open(player);
                })
                .addAction(
                    new ItemTemplate(
                        3,
                        Material.GLOBE_BANNER_PATTERN,
                        BasicMenu.applyTitleFormat("覆盖"),
                        Component.text("用当前设置覆盖 "),
                        Component.text(clickedOption.getCompareKey() + " 里原来的内容")
                    ),
                    clickType -> {
                        this.settingsData.saveSettings(clickedOption.getCompareKey(), this.settingsBuilder.view());
                        context.close(player);
                    }
                )
                .addAction(new ItemTemplate(4, Material.AMETHYST_SHARD, BasicMenu.applyTitleFormat("设为默认")), clickType -> {
                    this.settingsData.setDefaultSettings(clickedOption.getCompareKey());
                    context.close(player);
                })
                .addCloseAction(new ItemTemplate(8, Material.DIAMOND, BasicMenu.applyTitleFormat("返回")))
                .open(player);
        }
    }

    @Override
    public void beforeOpening(HumanEntity player) {
        this.addAction(SAVE_PRESET, arguments -> new UserInputMenu(this.getMenuBoard(), Component.text("预设名称"), input -> {
                this.settingsData.saveSettings(input, this.settingsBuilder.view());
                this.beforeOpening(arguments.player());
            }, "my_settings").open(player));
        this.clearItems();
        List<ItemTemplate> items = new ArrayList<>();

        for (String preset : this.settingsData.getPresetNames()) {
            boolean def = preset.equals(this.settingsData.getDefaultSettingsName());
            Component name = LegacyComponentSerializer.legacySection().deserialize(preset);
            if (def) {
                name = name.append(Component.text("（默认）").color(NamedTextColor.LIGHT_PURPLE));
            }

            ItemTemplate item = new ItemTemplate(Material.GLOBE_BANNER_PATTERN, name)
                .addDescription(
                    "input",
                    5,
                    Menu.INPUT_LEFT_CLICK.append((Component)Component.text("套用")),
                    Menu.INPUT_RIGHT_CLICK.append((Component)Component.text("更多操作"))
                )
                .setCompareKey(preset);
            items.add(item);
        }

        this.addItemsToSelect(items);
        super.beforeOpening(player);
    }

    @Override
    public void beforeClosing(HumanEntity player) {
        this.settingsBuilder.settingsUpdated();
        super.beforeClosing(player);
    }
}
