package io.github.steaf23.bingoreloaded.gui.inventory.creator;

import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.tasks.BingoStatistic;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import io.github.steaf23.bingoreloaded.tasks.data.StatisticTask;
import io.github.steaf23.playerdisplay.inventory.BasicMenu;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import io.github.steaf23.playerdisplay.util.BlockColor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.Statistic;
import org.bukkit.entity.EntityType;

public class StatisticSelectionMenu extends BasicMenu {
    public String listName;
    protected static final ItemTemplate QUIT = new ItemTemplate(
        49, Material.REDSTONE, BingoMessage.MENU_SAVE_EXIT.asPhrase().color(NamedTextColor.RED).decorate(TextDecoration.BOLD)
    );

    public StatisticSelectionMenu(MenuBoard menuBoard, String listName) {
        super(menuBoard, Component.text("Pick Statistics"), 6);
        this.listName = listName;
        this.addAction(new ItemTemplate(1, 0, Material.FEATHER, BasicMenu.applyTitleFormat("Travel")), args -> this.createTravelMenu().open(args.player()));
        this.addAction(
            new ItemTemplate(3, 0, Material.DIAMOND_SWORD, BasicMenu.applyTitleFormat("Kill")),
            args -> this.createEntityMenu(Statistic.KILL_ENTITY).open(args.player())
        );
        this.addAction(
            new ItemTemplate(5, 0, Material.SKELETON_SKULL, BasicMenu.applyTitleFormat("Get Killed")),
            args -> this.createEntityMenu(Statistic.ENTITY_KILLED_BY).open(args.player())
        );
        this.addAction(
            new ItemTemplate(7, 0, Material.STONECUTTER, BasicMenu.applyTitleFormat("Block Interactions")),
            args -> this.createBlockInteractMenu().open(args.player())
        );
        this.addAction(
            new ItemTemplate(1, 2, Material.CHEST, BasicMenu.applyTitleFormat("Container Interactions")),
            args -> this.createContainerMenu().open(args.player())
        );
        this.addAction(
            new ItemTemplate(3, 2, Material.DIAMOND_PICKAXE, BasicMenu.applyTitleFormat("Mine Block")),
            args -> this.createBlockMenu(Statistic.MINE_BLOCK).open(args.player())
        );
        this.addAction(
            new ItemTemplate(5, 2, Material.HOPPER, BasicMenu.applyTitleFormat("Drop Item")), args -> this.createItemMenu(Statistic.DROP).open(args.player())
        );
        this.addAction(
            new ItemTemplate(7, 2, Material.SHEARS, BasicMenu.applyTitleFormat("Use/Place Item")),
            args -> this.createItemMenu(Statistic.USE_ITEM).open(args.player())
        );
        this.addAction(
            new ItemTemplate(1, 4, Material.DEAD_BUSH, BasicMenu.applyTitleFormat("Break Item")),
            args -> this.createItemMenu(Statistic.BREAK_ITEM).open(args.player())
        );
        this.addAction(
            new ItemTemplate(3, 4, Material.CRAFTING_TABLE, BasicMenu.applyTitleFormat("Craft Item")),
            args -> this.createItemMenu(Statistic.CRAFT_ITEM).open(args.player())
        );
        this.addAction(
            new ItemTemplate(5, 4, Material.REDSTONE, BasicMenu.applyTitleFormat("Damage Related")), args -> this.createDamageMenu().open(args.player())
        );
        this.addAction(new ItemTemplate(7, 4, Material.BAKED_POTATO, BasicMenu.applyTitleFormat("Other")), args -> this.createMiscMenu().open(args.player()));
        this.addCloseAction(QUIT);
        this.addItems(
            new ItemTemplate[]{
                BLANK.copyToSlot(45),
                BLANK.copyToSlot(46),
                BLANK.copyToSlot(47),
                BLANK.copyToSlot(48),
                BLANK.copyToSlot(50),
                BLANK.copyToSlot(51),
                BLANK.copyToSlot(52),
                BLANK.copyToSlot(53)
            }
        );
    }

    private TaskPickerMenu createEntityMenu(Statistic stat) {
        List<EntityType> entities = Arrays.stream(EntityType.values()).filter(BingoStatistic::isEntityValidForStatistic).toList();
        List<GameTask> tasks = new ArrayList<>();
        entities.forEach(e -> tasks.add(new GameTask(new StatisticTask(new BingoStatistic(stat, e)), GameTask.TaskDisplayMode.NON_ITEMS_UNIQUE)));
        return new TaskPickerMenu(this.getMenuBoard(), "Select Entities", tasks, this.listName);
    }

    private TaskPickerMenu createBlockMenu(Statistic stat) {
        Set<Material> glassPanes = new HashSet<>();

        for (BlockColor color : BlockColor.values()) {
            glassPanes.add(color.glassPane);
        }

        List<GameTask> tasks = new ArrayList<>();

        for (Material m : Material.values()) {
            if (!m.name().contains("LEGACY_") && !glassPanes.contains(m) && m.isBlock() && m.isItem() && !m.isAir()) {
                tasks.add(new GameTask(new StatisticTask(new BingoStatistic(stat, m)), GameTask.TaskDisplayMode.NON_ITEMS_UNIQUE));
            }
        }

        return new TaskPickerMenu(this.getMenuBoard(), "Select Blocks", tasks, this.listName);
    }

    private TaskPickerMenu createItemMenu(Statistic stat) {
        Set<Material> glassPanes = new HashSet<>();

        for (BlockColor color : BlockColor.values()) {
            glassPanes.add(color.glassPane);
        }

        List<GameTask> tasks = new ArrayList<>();

        for (Material m : Material.values()) {
            if (!m.name().contains("LEGACY_") && !glassPanes.contains(m) && m.isItem() && !m.isAir()) {
                tasks.add(new GameTask(new StatisticTask(new BingoStatistic(stat, m)), GameTask.TaskDisplayMode.NON_ITEMS_UNIQUE));
            }
        }

        return new TaskPickerMenu(this.getMenuBoard(), "Select Items", tasks, this.listName);
    }

    public TaskPickerMenu createTravelMenu() {
        List<GameTask> tasks = new ArrayList<>();

        for (Statistic stat : BingoStatistic.getStatisticsOfCategory(BingoStatistic.StatisticCategory.TRAVEL)) {
            tasks.add(new GameTask(new StatisticTask(new BingoStatistic(stat)), GameTask.TaskDisplayMode.NON_ITEMS_UNIQUE));
        }

        return new TaskPickerMenu(this.getMenuBoard(), "Travel Statistics", tasks, this.listName);
    }

    private TaskPickerMenu createContainerMenu() {
        List<GameTask> tasks = new ArrayList<>();
        BingoStatistic.getStatisticsOfCategory(BingoStatistic.StatisticCategory.CONTAINER_INTERACT)
            .forEach(stat -> tasks.add(new GameTask(new StatisticTask(new BingoStatistic(stat)), GameTask.TaskDisplayMode.NON_ITEMS_UNIQUE)));
        return new TaskPickerMenu(this.getMenuBoard(), "Container Statistics", tasks, this.listName);
    }

    private TaskPickerMenu createBlockInteractMenu() {
        List<GameTask> tasks = new ArrayList<>();
        BingoStatistic.getStatisticsOfCategory(BingoStatistic.StatisticCategory.BLOCK_INTERACT)
            .forEach(stat -> tasks.add(new GameTask(new StatisticTask(new BingoStatistic(stat)), GameTask.TaskDisplayMode.NON_ITEMS_UNIQUE)));
        return new TaskPickerMenu(this.getMenuBoard(), "Select Blocks", tasks, this.listName);
    }

    private TaskPickerMenu createDamageMenu() {
        List<GameTask> tasks = new ArrayList<>();
        BingoStatistic.getStatisticsOfCategory(BingoStatistic.StatisticCategory.DAMAGE)
            .forEach(stat -> tasks.add(new GameTask(new StatisticTask(new BingoStatistic(stat)), GameTask.TaskDisplayMode.NON_ITEMS_UNIQUE)));
        return new TaskPickerMenu(this.getMenuBoard(), "Damage Statistics", tasks, this.listName);
    }

    private TaskPickerMenu createMiscMenu() {
        List<GameTask> tasks = new ArrayList<>();
        BingoStatistic.getStatisticsOfCategory(BingoStatistic.StatisticCategory.OTHER).forEach(stat -> {
            switch (stat) {
                default:
                    tasks.add(new GameTask(new StatisticTask(new BingoStatistic(stat)), GameTask.TaskDisplayMode.NON_ITEMS_UNIQUE));
                case TIME_SINCE_DEATH:
                case TIME_SINCE_REST:
                case TOTAL_WORLD_TIME:
                case LEAVE_GAME:
            }
        });
        return new TaskPickerMenu(this.getMenuBoard(), "Other Statistics", tasks, this.listName);
    }
}
