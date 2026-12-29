package io.github.steaf23.playerdisplay.inventory;

import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import io.github.steaf23.playerdisplay.util.PlayerDisplayTranslationKey;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;

public abstract class PaginatedSelectionMenu extends BasicMenu {
    public static final int ITEMS_PER_PAGE = 45;
    private final List<ItemTemplate> allItems;
    private final List<ItemTemplate> selectedItems;
    private Function<ItemTemplate, Boolean> customFilter;
    private final List<ItemTemplate> filteredItems;
    private int pageAmount;
    private int currentPage;
    private String keywordFilter;
    public FilterType filterType;
    private final ItemTemplate filterItem;
    private final ItemTemplate nextPageItem;
    private final ItemTemplate previousPageItem;
    protected static final ItemTemplate NEXT = new ItemTemplate(
        8, 5, Material.STRUCTURE_VOID, PlayerDisplayTranslationKey.MENU_NEXT.translate().color(NamedTextColor.LIGHT_PURPLE).decorate(TextDecoration.BOLD)
    );
    protected static final ItemTemplate PREVIOUS = new ItemTemplate(
        0, 5, Material.BARRIER, PlayerDisplayTranslationKey.MENU_PREVIOUS.translate().color(NamedTextColor.LIGHT_PURPLE).decorate(TextDecoration.BOLD)
    );
    protected static final ItemTemplate CLOSE = new ItemTemplate(
        4, 5, Material.REDSTONE, PlayerDisplayTranslationKey.MENU_SAVE_EXIT.translate().color(NamedTextColor.RED).decorate(TextDecoration.BOLD)
    );
    protected static final ItemTemplate FILTER = new ItemTemplate(
        1, 5, Material.SPYGLASS, PlayerDisplayTranslationKey.MENU_FILTER.translate().color(NamedTextColor.GOLD).decorate(TextDecoration.BOLD)
    );

    public abstract void onOptionClickedDelegate(InventoryClickEvent var1, ItemTemplate var2, HumanEntity var3);

    public PaginatedSelectionMenu(MenuBoard board, Component initialTitle, List<ItemTemplate> options, Function<ItemTemplate, Boolean> customFilter) {
        this(board, initialTitle, options, FilterType.CUSTOM);
        this.customFilter = customFilter;
    }

    public PaginatedSelectionMenu(MenuBoard board, Component initialTitle, List<ItemTemplate> options, FilterType filterType) {
        super(board, initialTitle, 6);
        this.filterItem = FILTER.copy();
        this.nextPageItem = NEXT.copy();
        this.previousPageItem = PREVIOUS.copy();
        this.filterType = filterType;
        this.addAction(this.nextPageItem, args -> this.nextPage());
        if (filterType == FilterType.NONE) {
            this.addItem(BLANK.copyToSlot(1, 5));
        } else {
            this.addAction(
                this.filterItem,
                args -> new UserInputMenu(
                            board, Component.text("Filter by name"), this::applyFilter, this.keywordFilter.isBlank() ? "name" : this.keywordFilter
                        )
                        .open(args.player())
            );
        }

        this.addAction(this.previousPageItem, args -> this.previousPage());
        this.addItems(
            new ItemTemplate[]{BLANK.copyToSlot(2, 5), BLANK.copyToSlot(3, 5), BLANK.copyToSlot(5, 5), BLANK.copyToSlot(6, 5), BLANK.copyToSlot(7, 5)}
        );
        this.addCloseAction(CLOSE.copy());
        this.currentPage = 0;
        this.allItems = options;
        this.selectedItems = new ArrayList<>();
        this.filteredItems = new ArrayList<>(options);
        this.keywordFilter = "";
        this.clearFilter();
    }

    @Override
    public boolean onClick(InventoryClickEvent event, HumanEntity player, int clickedSlot, ClickType clickType) {
        boolean cancel = super.onClick(event, player, clickedSlot, clickType);
        boolean isValidSlot = 45 * this.currentPage + event.getRawSlot() < this.filteredItems.size() && event.getRawSlot() < 45;
        if (isValidSlot) {
            ItemTemplate item = this.filteredItems.get(45 * this.currentPage + event.getRawSlot());
            this.onOptionClickedDelegate(event, item.setSlot(clickedSlot), player);
        }

        return cancel;
    }

    public void applyFilter(String filter) {
        if (this.filterType != FilterType.NONE) {
            this.keywordFilter = filter;
            this.filterItem.setLore(Component.text("{" + this.keywordFilter + "}"));
            this.addItem(this.filterItem);
            this.filteredItems.clear();

            Function<ItemTemplate, Boolean> filterCriteria = switch (this.filterType) {
                case NONE -> itemx -> true;
                case ITEM_KEY -> itemx -> itemx.getCompareKey().contains(this.keywordFilter);
                case MATERIAL -> itemx -> {
                String name = itemx.getMaterial().name().replace("_", " ");
                return name.toLowerCase().contains(this.keywordFilter.toLowerCase());
            };
                case DISPLAY_NAME -> itemx -> itemx.getPlainTextName().toLowerCase().contains(this.keywordFilter.toLowerCase());
                case CUSTOM -> this.customFilter;
            };

            for (ItemTemplate item : this.allItems) {
                if (filterCriteria.apply(item)) {
                    this.filteredItems.add(item);
                }
            }

            this.currentPage = 0;
            this.updatePageAmount();
            this.updatePage();
        }
    }

    public String getFilter() {
        return this.keywordFilter;
    }

    public void addItemsToSelect(Collection<ItemTemplate> newItems) {
        while (!this.allItems.isEmpty()) {
            ItemTemplate lastItem = this.allItems.getLast();
            if (lastItem.isEmpty()) {
                this.allItems.remove(lastItem);
                continue;
            }
            break;
        }

        this.allItems.addAll(newItems);
        this.clearFilter();
    }

    public void removeItems(int... itemIndices) {
        while (!this.allItems.isEmpty()) {
            ItemTemplate lastItem = this.allItems.getLast();
            if (lastItem.isEmpty()) {
                this.allItems.remove(lastItem);
                continue;
            }
            break;
        }

        for (int i : itemIndices) {
            this.allItems.remove(i);
        }

        this.updatePage();
    }

    public void clearItems() {
        this.allItems.clear();
        this.updatePage();
    }

    public List<ItemTemplate> getAllItems() {
        return this.allItems;
    }

    public List<ItemTemplate> getSelectedItems() {
        return this.selectedItems;
    }

    public void selectItem(ItemTemplate item, boolean value) {
        if (this.allItems.contains(item)) {
            if (value) {
                this.selectedItems.add(item);
            } else {
                this.selectedItems.remove(item);
            }

            item.setGlowing(value);
            this.allItems.set(this.allItems.indexOf(item), item);
            this.updatePage();
        }
    }

    protected void nextPage() {
        this.updatePageAmount();
        this.currentPage = Math.floorMod(this.currentPage + 1, this.pageAmount);
        this.updatePage();
    }

    protected void previousPage() {
        this.updatePageAmount();
        this.currentPage = Math.floorMod(this.currentPage - 1, this.pageAmount);
        this.updatePage();
    }

    protected void updatePage() {
        this.updatePageAmount();
        int startingIndex = this.currentPage * 45;

        for (int i = 0; i < 45; i++) {
            if (startingIndex + i < this.filteredItems.size()) {
                this.addItem(this.filteredItems.get(startingIndex + i).copyToSlot(i));
            } else {
                this.addItem(ItemTemplate.EMPTY.copyToSlot(i));
            }
        }

        Component pageCountDesc = Component.text(String.format("%02d", this.currentPage + 1) + "/" + String.format("%02d", this.pageAmount));
        this.nextPageItem.setLore(pageCountDesc);
        this.previousPageItem.setLore(pageCountDesc);
        this.addItems(new ItemTemplate[]{this.nextPageItem, this.previousPageItem});
    }

    private void updatePageAmount() {
        this.pageAmount = Math.max(1, (int)Math.ceil((double)this.filteredItems.size() / 45.0));
    }

    public void replaceItem(ItemTemplate newItem, int slot) {
        ItemTemplate oldItem = this.filteredItems.get(45 * this.currentPage + slot);
        this.replaceItem(newItem, oldItem);
    }

    public void replaceItem(ItemTemplate newItem, ItemTemplate oldItem) {
        if (this.allItems.contains(oldItem)) {
            this.allItems.set(this.allItems.indexOf(oldItem), newItem);
            if (this.filteredItems.contains(oldItem)) {
                this.filteredItems.set(this.filteredItems.indexOf(oldItem), newItem);
            }

            this.selectedItems.remove(oldItem);
        }
    }

    public void clearFilter() {
        if (this.filterType == FilterType.NONE) {
            this.filteredItems.clear();
            this.filteredItems.addAll(this.allItems);
            this.updatePage();
        }

        this.applyFilter("");
    }
}
