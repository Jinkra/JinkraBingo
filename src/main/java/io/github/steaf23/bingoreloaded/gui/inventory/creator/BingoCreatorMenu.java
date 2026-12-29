package io.github.steaf23.bingoreloaded.gui.inventory.creator;

import io.github.steaf23.bingoreloaded.data.BingoCardData;
import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.data.TaskListData;
import io.github.steaf23.bingoreloaded.util.BingoPlayerSender;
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
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;

public class BingoCreatorMenu extends BasicMenu {
    private final BingoCardData cardsData = new BingoCardData();
    public static final ItemTemplate CARD = new ItemTemplate(
        11, Material.FILLED_MAP, BasicMenu.applyTitleFormat("Edit Cards"), Component.text("Click to view and edit bingo cards!")
    );
    public static final ItemTemplate LIST = new ItemTemplate(
        15, Material.PAPER, BasicMenu.applyTitleFormat("Edit Lists"), Component.text("Click to view and edit bingo lists!")
    );

    public BingoCreatorMenu(MenuBoard manager) {
        super(manager, Component.text("Card Creator"), 3);
        this.addAction(CARD, arguments -> this.createCardPicker().open(arguments.player()));
        this.addAction(LIST, arguments -> this.createListPicker().open(arguments.player()));
    }

    private BasicMenu createCardPicker() {
        return new PaginatedSelectionMenu(this.getMenuBoard(), Component.text("Choose A Card"), new ArrayList(), FilterType.DISPLAY_NAME) {
            private static final ItemTemplate CREATE_CARD = new ItemTemplate(
                51, Material.EMERALD, ((TextComponent)Component.text("New Card").color(NamedTextColor.GREEN)).decorate(TextDecoration.BOLD)
            );

            @Override
            public void beforeOpening(HumanEntity player) {
                this.addAction(CREATE_CARD, args -> BingoCreatorMenu.this.createCard(args.player()));
                this.clearItems();
                List<ItemTemplate> items = new ArrayList<>();

                for (String card : BingoCreatorMenu.this.cardsData.getCardNames()) {
                    ItemTemplate item = new ItemTemplate(
                            Material.FILLED_MAP,
                            Component.text(card),
                            Component.text("This card contains " + BingoCreatorMenu.this.cardsData.getListNames(card).size() + " list(s)")
                        )
                        .addDescription("input", 5, Menu.INPUT_RIGHT_CLICK.append((Component)Component.text("more options")));
                    items.add(item);
                }

                this.addItemsToSelect(items);
            }

            @Override
            public void onOptionClickedDelegate(InventoryClickEvent event, ItemTemplate clickedOption, HumanEntity player) {
                if (event.getClick() == ClickType.LEFT) {
                    BingoCreatorMenu.this.openCardEditor(clickedOption.getPlainTextName(), player);
                } else if (event.getClick() == ClickType.RIGHT) {
                    BingoCreatorMenu.this.createCardContext(clickedOption.getPlainTextName()).open(player);
                }
            }
        };
    }

    private BasicMenu createListPicker() {
        return new PaginatedSelectionMenu(this.getMenuBoard(), Component.text("Choose A List"), new ArrayList(), FilterType.DISPLAY_NAME) {
            private static final ItemTemplate CREATE_LIST = new ItemTemplate(
                51, Material.EMERALD, ((TextComponent)Component.text("New List").color(NamedTextColor.GREEN)).decorate(TextDecoration.BOLD)
            );

            @Override
            public void beforeOpening(HumanEntity player) {
                TaskListData listsData = new TaskListData();
                this.addAction(CREATE_LIST, p -> BingoCreatorMenu.this.createList(player));
                this.clearItems();
                List<ItemTemplate> items = new ArrayList<>();

                for (String list : listsData.getListNames()) {
                    ItemTemplate item = new ItemTemplate(
                            Material.PAPER, Component.text(list), Component.text("This list contains " + listsData.getTaskCount(list) + " task(s)")
                        )
                        .addDescription("input", 5, Menu.INPUT_RIGHT_CLICK.append((Component)Component.text("more options")));
                    items.add(item);
                }

                this.addItemsToSelect(items);
            }

            @Override
            public void onOptionClickedDelegate(InventoryClickEvent event, ItemTemplate clickedOption, HumanEntity player) {
                if (event.getClick() == ClickType.LEFT) {
                    BingoCreatorMenu.this.openListEditor(clickedOption.getPlainTextName(), player);
                } else if (event.getClick() == ClickType.RIGHT) {
                    BingoCreatorMenu.this.createListContext(clickedOption.getPlainTextName()).open(player);
                }
            }
        };
    }

    public void createCard(HumanEntity player) {
        new UserInputMenu(this.getMenuBoard(), Component.text("Enter new card name"), input -> {
            if (!input.isEmpty()) {
                this.openCardEditor(input.toLowerCase().replace(" ", "_"), player);
            }
        }, "name").open(player);
    }

    public void createList(HumanEntity player) {
        new UserInputMenu(this.getMenuBoard(), Component.text("Enter new list name"), input -> {
            if (!input.isEmpty()) {
                this.openListEditor(input.toLowerCase().replace(" ", "_"), player);
            }
        }, "name").open(player);
    }

    private void openCardEditor(String cardName, HumanEntity player) {
        if (BingoCardData.DEFAULT_CARD_NAMES.contains(cardName)) {
            BingoPlayerSender.sendMessage(
                Component.text("Cannot edit default card, use right click to duplicate them instead!").color(NamedTextColor.RED), player
            );
        } else {
            CardEditorMenu editor = new CardEditorMenu(this.getMenuBoard(), cardName, this.cardsData);
            editor.open(player);
        }
    }

    private void openListEditor(String listName, HumanEntity player) {
        if (TaskListData.DEFAULT_LIST_NAMES.contains(listName)) {
            BingoPlayerSender.sendMessage(
                Component.text("Cannot edit default lists, use right click to duplicate them instead!").color(NamedTextColor.RED), player
            );
        } else {
            ListEditorMenu editor = new ListEditorMenu(this.getMenuBoard(), listName);
            editor.open(player);
        }
    }

    public BasicMenu createCardContext(String cardName) {
        BasicMenu context = new BasicMenu(this.getMenuBoard(), Component.text(cardName), 1);
        context.addAction(new ItemTemplate(0, Material.BARRIER, BasicMenu.applyTitleFormat("Remove")), args -> {
                this.cardsData.removeCard(cardName);
                context.close(args.player());
            })
            .addAction(new ItemTemplate(1, Material.SHULKER_SHELL, BasicMenu.applyTitleFormat("Duplicate")), args -> {
                this.cardsData.duplicateCard(cardName);
                context.close(args.player());
            })
            .addAction(
                new ItemTemplate(2, Material.NAME_TAG, BasicMenu.applyTitleFormat("Change Name")),
                args -> new UserInputMenu(this.getMenuBoard(), Component.text("Change name to"), input -> {
                        this.cardsData.renameCard(cardName, input);
                        context.close(args.player());
                    }, cardName).open(args.player())
            )
            .addCloseAction(new ItemTemplate(8, Material.DIAMOND, BasicMenu.applyTitleFormat(BingoMessage.MENU_EXIT.asPhrase())));
        return context;
    }

    public BasicMenu createListContext(String listName) {
        TaskListData listsData = this.cardsData.lists();
        BasicMenu context = new BasicMenu(this.getMenuBoard(), Component.text(listName), 1);
        context.addAction(new ItemTemplate(0, Material.BARRIER, BasicMenu.applyTitleFormat("Remove")), args -> {
                listsData.removeList(listName);
                context.close(args.player());
            })
            .addAction(new ItemTemplate(1, Material.SHULKER_SHELL, BasicMenu.applyTitleFormat("Duplicate")), args -> {
                listsData.duplicateList(listName);
                context.close(args.player());
            })
            .addAction(
                new ItemTemplate(2, Material.NAME_TAG, BasicMenu.applyTitleFormat("Change Name")),
                args -> new UserInputMenu(this.getMenuBoard(), Component.text("Change name to"), input -> {
                        listsData.renameList(listName, input);
                        context.close(args.player());
                    }, listName).open(args.player())
            )
            .addCloseAction(new ItemTemplate(8, Material.DIAMOND, BasicMenu.applyTitleFormat(BingoMessage.MENU_EXIT.asPhrase())));
        return context;
    }
}
