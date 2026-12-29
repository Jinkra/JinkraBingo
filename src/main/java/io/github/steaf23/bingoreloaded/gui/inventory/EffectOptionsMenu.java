package io.github.steaf23.bingoreloaded.gui.inventory;

import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.settings.BingoSettingsBuilder;
import io.github.steaf23.playerdisplay.inventory.BasicMenu;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import java.util.EnumSet;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;

public class EffectOptionsMenu extends BasicMenu {
    private final EnumSet<EffectOptionFlags> flags;
    private final BingoSettingsBuilder settingsBuilder;

    public EffectOptionsMenu(MenuBoard menuBoard, BingoSettingsBuilder settings) {
        super(menuBoard, BingoMessage.OPTIONS_EFFECTS.asPhrase(), 6);
        this.settingsBuilder = settings;
        this.flags = settings.view().effects();

        for (int i = 0; i < 8; i++) {
            this.addItem(BLANK.copyToSlot(i, 5));
        }

        this.addEffectAction(EffectOptionFlags.NIGHT_VISION, 5, 3, Material.GOLDEN_CARROT);
        this.addEffectAction(EffectOptionFlags.WATER_BREATHING, 3, 3, Material.PUFFERFISH);
        this.addEffectAction(EffectOptionFlags.FIRE_RESISTANCE, 7, 3, Material.MAGMA_CREAM);
        this.addEffectAction(EffectOptionFlags.NO_FALL_DAMAGE, 2, 1, Material.NETHERITE_BOOTS);
        this.addEffectAction(EffectOptionFlags.SPEED, 1, 3, Material.FEATHER);
        this.addEffectAction(EffectOptionFlags.NO_DURABILITY, 6, 1, Material.NETHERITE_PICKAXE);
        this.addEffectAction(EffectOptionFlags.KEEP_INVENTORY, 4, 1, Material.CHEST);
        this.addCloseAction(
            new ItemTemplate(8, 5, Material.DIAMOND, BingoMessage.MENU_SAVE_EXIT.asPhrase().color(NamedTextColor.AQUA).decorate(TextDecoration.BOLD))
        );
    }

    private void addEffectAction(EffectOptionFlags flag, int slotX, int slotY, Material material) {
        ItemTemplate item = new ItemTemplate(slotX, slotY, material, null);
        this.updateUI(flag, item);
        this.addAction(item, player -> {
            this.toggleOption(flag);
            this.updateUI(flag, item);
        });
    }

    private void toggleOption(EffectOptionFlags flag) {
        if (this.flags.contains(flag)) {
            this.flags.remove(flag);
        } else {
            this.flags.add(flag);
        }
    }

    public void updateUI(EffectOptionFlags flag, ItemTemplate item) {
        if (this.flags.contains(flag)) {
            item.setName(
                Component.text()
                    .append(new Component[]{flag.displayName(), Component.text(" "), BingoMessage.EFFECTS_ENABLED.asPhrase()})
                    .color(NamedTextColor.GREEN)
                    .decorate(TextDecoration.BOLD)
                    .build()
            );
            item.setLore(BingoMessage.EFFECTS_ENABLE.asMultiline(NamedTextColor.GREEN));
        } else {
            item.setName(
                Component.text()
                    .append(new Component[]{flag.displayName(), Component.text(" "), BingoMessage.EFFECTS_DISABLED.asPhrase()})
                    .color(NamedTextColor.RED)
                    .decorate(TextDecoration.BOLD)
                    .build()
            );
            item.setLore(BingoMessage.EFFECTS_DISABLE.asMultiline(NamedTextColor.RED));
        }
    }

    @Override
    public void beforeClosing(HumanEntity player) {
        this.settingsBuilder.effects(this.flags);
        super.beforeClosing(player);
    }
}
