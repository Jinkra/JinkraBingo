package io.github.steaf23.bingoreloaded.gui.inventory.creator;

import io.github.steaf23.bingoreloaded.data.BingoCardData;
import io.github.steaf23.playerdisplay.inventory.BasicMenu;
import io.github.steaf23.playerdisplay.inventory.FilterType;
import io.github.steaf23.playerdisplay.inventory.Menu;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.PaginatedSelectionMenu;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;

public class CardEditorMenu extends PaginatedSelectionMenu {
    public final String cardName;
    public final BingoCardData cardsData;
    private static final ItemTemplate ADD_LIST = new ItemTemplate(
        51, Material.EMERALD, ((TextComponent)Component.text("Add Item List").color(NamedTextColor.GREEN)).decorate(TextDecoration.BOLD)
    );

    public CardEditorMenu(MenuBoard menuBoard, String cardName, BingoCardData cardsData) {
        super(menuBoard, Component.text("Editing '" + cardName + "'"), new ArrayList<>(), FilterType.DISPLAY_NAME);
        this.cardName = cardName;
        this.cardsData = cardsData;
        this.addAction(
            ADD_LIST,
            arguments -> this.createListPicker(result -> cardsData.setList(cardName, result, cardsData.lists().getTaskCount(result), 1))
                    .open(arguments.player())
        );
    }

    @Override
    public void onOptionClickedDelegate(InventoryClickEvent event, ItemTemplate clickedOption, HumanEntity player) {
        String listName = clickedOption.getPlainTextName();
        if (!listName.isEmpty()) {
            if (event.getClick() == ClickType.LEFT) {
                new ListValueEditorMenu(
                        this.getMenuBoard(),
                        this,
                        listName,
                        this.cardsData.getListMax(this.cardName, listName),
                        this.cardsData.getListMin(this.cardName, listName)
                    )
                    .open(player);
            } else if (event.getClick() == ClickType.RIGHT) {
                this.cardsData.removeList(this.cardName, listName);
                this.updateCardDisplay();
            }
        }
    }

    @Override
    public void beforeOpening(HumanEntity player) {
        super.beforeOpening(player);
        this.updateCardDisplay();
    }

    public void updateCardDisplay() {
        this.clearItems();
        List<ItemTemplate> newItems = new ArrayList<>();

        for (String listName : this.cardsData.getListNames(this.cardName)) {
            ItemTemplate item = new ItemTemplate(
                Material.MAP, Component.text(listName), Component.text("This list contains " + this.cardsData.lists().getTaskCount(listName) + " task(s)")
            );
            item.addDescription(
                "input",
                5,
                Menu.INPUT_LEFT_CLICK.append((Component)Component.text("edit distribution")),
                Menu.INPUT_RIGHT_CLICK.append((Component)Component.text("remove this list"))
            );
            item.setAmount(Math.max(1, this.cardsData.getListMax(this.cardName, listName)));
            newItems.add(item);
        }

        this.addItemsToSelect(newItems);
        this.applyFilter(this.getFilter());
    }

    private BasicMenu createListPicker(final Consumer<String> result) {
        List<ItemTemplate> items = new ArrayList<>();

        for (String listName : this.cardsData.lists().getListNames()) {
            items.add(
                new ItemTemplate(
                        Material.PAPER,
                        Component.text(listName),
                        Component.text("This list contains " + this.cardsData.lists().getTaskCount(listName) + " task(s)"),
                        Component.text("Click to select").color(NamedTextColor.GRAY)
                    )
                    .setCompareKey(listName)
            );
        }

        return new PaginatedSelectionMenu(this.getMenuBoard(), Component.text("Pick A List"), items, FilterType.DISPLAY_NAME) {
            @Override
            public void onOptionClickedDelegate(InventoryClickEvent event, ItemTemplate clickedOption, HumanEntity player) {
                result.accept(clickedOption.getCompareKey());
                this.close(player);
            }
        };
    }
}
