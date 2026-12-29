package io.github.steaf23.playerdisplay.inventory;

import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import io.github.steaf23.playerdisplay.util.PlayerDisplayTranslationKey;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.inventory.InventoryType;

public class UserInputMenu extends BasicMenu {
    private final Consumer<String> resultAction;
    private String text;
    private final ItemTemplate save = new ItemTemplate(
        2, Material.EMERALD, PlayerDisplayTranslationKey.MENU_ACCEPT.translate().color(NamedTextColor.GREEN).decorate(TextDecoration.BOLD)
    );
    private static final ItemTemplate CLEAR = new ItemTemplate(
        1, Material.HOPPER, PlayerDisplayTranslationKey.MENU_CLEAR_FILTER.translate().color(NamedTextColor.GRAY).decorate(TextDecoration.BOLD)
    );

    public UserInputMenu(MenuBoard manager, Component initialTitle, Consumer<String> result, String startingText) {
        super(manager, initialTitle, InventoryType.ANVIL);
        this.resultAction = result;
        this.text = "";
        this.addItem(new ItemTemplate(0, Material.NAME_TAG, Component.text(startingText)));
        this.addCloseAction(this.save);
        this.addAction(CLEAR.copy(), args -> {
            this.text = "";
            this.close(args.player());
        });
    }

    public void handleTextChanged(String newText) {
        this.text = newText;
        this.addItem(this.save.setLore(Component.text(this.text)));
    }

    @Override
    public void close(HumanEntity player) {
        super.close(player);
        this.resultAction.accept(this.text);
    }
}
