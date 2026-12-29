package io.github.steaf23.bingoreloaded.gui.inventory;

import io.github.steaf23.bingoreloaded.settings.BingoSettingsBuilder;
import io.github.steaf23.bingoreloaded.slatt.SlattMenu;
import io.github.steaf23.bingoreloaded.slatt.SlattUi;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;

/** 玩家效果：上面是图标，下面是开关，点哪个都行，立即生效。 */
public class EffectOptionsMenu extends SlattMenu {
    private final BingoSettingsBuilder settingsBuilder;

    public EffectOptionsMenu(MenuBoard menuBoard, BingoSettingsBuilder settings) {
        super(menuBoard, "玩家效果", 5);
        this.settingsBuilder = settings;
    }

    @Override
    protected void draw() {
        int column = 1;

        for (EffectOptionFlags flag : EffectOptionFlags.values()) {
            boolean enabled = this.settingsBuilder.view().effects().contains(flag);
            Material icon = switch (flag) {
                case NIGHT_VISION -> Material.GOLDEN_CARROT;
                case WATER_BREATHING -> Material.PUFFERFISH;
                case FIRE_RESISTANCE -> Material.MAGMA_CREAM;
                case NO_FALL_DAMAGE -> Material.FEATHER;
                case SPEED -> Material.SUGAR;
                case NO_DURABILITY -> Material.ANVIL;
                case KEEP_INVENTORY -> Material.CHEST;
            };
            this.addToggle(column, 1, icon, flag, enabled);
            this.addToggle(column, 2, enabled ? Material.LIME_DYE : Material.GRAY_DYE, flag, enabled);
            column++;
        }

        this.backButton(40);
    }

    private void addToggle(int column, int row, Material icon, EffectOptionFlags flag, boolean enabled) {
        ItemTemplate item = new ItemTemplate(
                column,
                row,
                icon,
                flag.displayName().color(SlattUi.GOLD).decorate(TextDecoration.BOLD),
                enabled ? SlattUi.text("✔ 已开启", SlattUi.GOOD) : SlattUi.text("已关闭", SlattUi.MUTED),
                SlattUi.hint(enabled ? "点击关闭" : "点击开启")
            )
            .setGlowing(enabled);
        this.addAction(item, args -> {
            this.settingsBuilder.toggleEffect(flag, !enabled);
            this.refresh();
        });
    }
}
