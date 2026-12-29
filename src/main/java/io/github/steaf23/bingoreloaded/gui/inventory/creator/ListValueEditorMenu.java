package io.github.steaf23.bingoreloaded.gui.inventory.creator;

import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.playerdisplay.inventory.BasicMenu;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import io.github.steaf23.playerdisplay.inventory.item.action.SpinBoxButtonAction;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;

public class ListValueEditorMenu extends BasicMenu {
    private static final ItemTemplate CANCEL = new ItemTemplate(
        39, Material.REDSTONE, BingoMessage.MENU_EXIT.asPhrase().color(NamedTextColor.RED).decorate(TextDecoration.BOLD)
    );
    private static final ItemTemplate SAVE = new ItemTemplate(
        41, Material.DIAMOND, BingoMessage.MENU_SAVE_EXIT.asPhrase().color(NamedTextColor.AQUA).decorate(TextDecoration.BOLD)
    );
    private static final ItemTemplate INFO = new ItemTemplate(
        0,
        Material.MAP,
        BasicMenu.applyTitleFormat("Edit list values"),
        Component.text("Here you can change how often"),
        Component.text("an item from this list "),
        Component.text("can appear on a card.")
    );
    private final CardEditorMenu cardEditor;
    public int minCount;
    public int maxCount;
    private final String listName;

    public ListValueEditorMenu(MenuBoard menuBoard, CardEditorMenu parent, String listName, int maxStart, int minStart) {
        super(menuBoard, Component.text("Updating Values"), 6);
        this.cardEditor = parent;
        this.listName = listName;
        this.minCount = minStart;
        this.maxCount = maxStart;
        ItemTemplate minCounter = new ItemTemplate(2, 2, Material.TARGET, BasicMenu.applyTitleFormat(String.valueOf(this.minCount)))
            .setLore(Component.text("Not less than " + this.minCount + " item(s)"), Component.text("will be picked from this list"));
        ItemTemplate maxCounter = new ItemTemplate(6, 2, Material.TARGET, BasicMenu.applyTitleFormat(String.valueOf(this.maxCount)))
            .setLore(Component.text("Not more than " + this.maxCount + " item(s)"), Component.text("will be picked from this list"));
        SpinBoxButtonAction minCounterButtonAction = new SpinBoxButtonAction(1, this.maxCount, minStart);
        this.addAction(minCounter, minCounterButtonAction);
        SpinBoxButtonAction maxCounterButtonAction = new SpinBoxButtonAction(
            this.minCount, Math.min(36, this.cardEditor.cardsData.lists().getTaskCount(listName)), maxStart, value -> {
                maxCounter.setName(BasicMenu.applyTitleFormat(String.valueOf(value)));
                maxCounter.setLore(Component.text("Not more than " + value + " item(s)"), Component.text("will be picked from this list"));
                this.maxCount = value;
                minCounterButtonAction.setMax(this.maxCount);
            }
        );
        minCounterButtonAction.setCallback(value -> {
            minCounter.setName(BasicMenu.applyTitleFormat(String.valueOf(value)));
            minCounter.setLore(Component.text("Not less than " + value + " item(s)"), Component.text("will be picked from this list"));
            this.minCount = value;
            maxCounterButtonAction.setMin(this.minCount);
        });
        this.addAction(maxCounter, maxCounterButtonAction);
        this.addAction(SAVE, arguments -> {
            this.setValueForList();
            this.close(arguments.player());
        });
        this.addItem(INFO);
        this.addCloseAction(CANCEL);
    }

    private void setValueForList() {
        this.cardEditor.cardsData.setList(this.cardEditor.cardName, this.listName, this.maxCount, this.minCount);
        this.cardEditor.updateCardDisplay();
    }
}
