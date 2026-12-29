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
        51, Material.EMERALD, ((TextComponent)Component.text("Add preset from current settings").color(NamedTextColor.GREEN)).decorate(TextDecoration.BOLD)
    );

    public SettingsPresetMenu(MenuBoard board, BingoSettingsBuilder settingsBuilder) {
        super(board, Component.text("Setting Presets"), new ArrayList<>(), FilterType.ITEM_KEY);
        this.settingsBuilder = settingsBuilder;
    }

    @Override
    public void onOptionClickedDelegate(InventoryClickEvent event, ItemTemplate clickedOption, HumanEntity player) {
        if (event.isLeftClick()) {
            this.settingsBuilder.fromOther(this.settingsData.getSettings(clickedOption.getCompareKey()));
            this.close(player);
        } else if (event.isRightClick()) {
            BasicMenu context = new BasicMenu(this.getMenuBoard(), clickedOption.getName(), 1);
            context.addAction(new ItemTemplate(0, Material.BARRIER, BasicMenu.applyTitleFormat("Remove")), clickType -> {
                    this.settingsData.removeSettings(clickedOption.getCompareKey());
                    context.close(player);
                })
                .addAction(new ItemTemplate(1, Material.SHULKER_SHELL, BasicMenu.applyTitleFormat("Duplicate")), clickType -> {
                    BingoSettings oldSettings = this.settingsData.getSettings(clickedOption.getCompareKey());
                    this.settingsData.saveSettings(clickedOption.getCompareKey() + "_copy", oldSettings);
                    context.close(player);
                })
                .addAction(new ItemTemplate(2, Material.NAME_TAG, BasicMenu.applyTitleFormat("Rename")), clickType -> {
                    BingoSettings oldSettings = this.settingsData.getSettings(clickedOption.getCompareKey());
                    this.settingsData.removeSettings(clickedOption.getCompareKey());
                    new UserInputMenu(this.getMenuBoard(), Component.text("Rename preset..."), input -> {
                        this.settingsData.saveSettings(input, oldSettings);
                        context.close(player);
                    }, clickedOption.getCompareKey()).open(player);
                })
                .addAction(
                    new ItemTemplate(
                        3,
                        Material.GLOBE_BANNER_PATTERN,
                        BasicMenu.applyTitleFormat("Overwrite"),
                        Component.text("This will overwrite the settings saved in "),
                        Component.text(clickedOption.getCompareKey() + " with the currently selected options!")
                    ),
                    clickType -> {
                        this.settingsData.saveSettings(clickedOption.getCompareKey(), this.settingsBuilder.view());
                        context.close(player);
                    }
                )
                .addAction(new ItemTemplate(4, Material.AMETHYST_SHARD, BasicMenu.applyTitleFormat("Set As Default")), clickType -> {
                    this.settingsData.setDefaultSettings(clickedOption.getCompareKey());
                    context.close(player);
                })
                .addCloseAction(new ItemTemplate(8, Material.DIAMOND, BasicMenu.applyTitleFormat("Exit")))
                .open(player);
        }
    }

    @Override
    public void beforeOpening(HumanEntity player) {
        this.addAction(SAVE_PRESET, arguments -> new UserInputMenu(this.getMenuBoard(), Component.text("Rename preset..."), input -> {
                this.settingsData.saveSettings(input, this.settingsBuilder.view());
                this.beforeOpening(arguments.player());
            }, "my_settings").open(player));
        this.clearItems();
        List<ItemTemplate> items = new ArrayList<>();

        for (String preset : this.settingsData.getPresetNames()) {
            boolean def = preset.equals(this.settingsData.getDefaultSettingsName());
            Component name = LegacyComponentSerializer.legacySection().deserialize(preset);
            if (def) {
                name = name.append(Component.text(" (default)").color(NamedTextColor.LIGHT_PURPLE));
            }

            ItemTemplate item = new ItemTemplate(Material.GLOBE_BANNER_PATTERN, name)
                .addDescription(
                    "input",
                    5,
                    Menu.INPUT_LEFT_CLICK.append((Component)Component.text("apply this preset")),
                    Menu.INPUT_RIGHT_CLICK.append((Component)Component.text("more options"))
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
