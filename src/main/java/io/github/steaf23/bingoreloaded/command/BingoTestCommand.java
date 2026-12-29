package io.github.steaf23.bingoreloaded.command;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.cards.TaskCard;
import io.github.steaf23.bingoreloaded.data.TexturedMenuData;
import io.github.steaf23.bingoreloaded.event.BingoTaskProgressCompletedEvent;
import io.github.steaf23.bingoreloaded.gameloop.phase.BingoGame;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import io.github.steaf23.playerdisplay.inventory.BasicMenu;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import io.github.steaf23.playerdisplay.inventory.item.action.ComboBoxButtonAction;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent.Builder;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.jetbrains.annotations.NotNull;

public class BingoTestCommand implements TabExecutor {
    private final BingoReloaded plugin;
    private final MenuBoard board;

    public BingoTestCommand(BingoReloaded plugin, MenuBoard board) {
        this.plugin = plugin;
        this.board = board;
    }

    @Override
    public boolean onCommand(@NonNull CommandSender commandSender, @NonNull Command command, @NonNull String s, String[] args) {
        if (commandSender instanceof Player p && !p.hasPermission("bingo.admin")) {
            return false;
        }

        if (args.length == 0) {
            return false;
        } else {
            String var11 = args[0];
            switch (var11) {
                case "complete":
                    if (args.length >= 3) {
                        Player player = Bukkit.getPlayer(args[1]);
                        if (player == null) {
                            return false;
                        }

                        BingoParticipant virtualPlayer = BingoReloaded.getInstance()
                            .getGameManager()
                            .getSession("world")
                            .teamManager
                            .getPlayerAsParticipant(player);
                        int taskIndex = Integer.parseInt(args[2]);
                        if (virtualPlayer == null) {
                            ConsoleMessenger.error("Cannot complete task " + args[2] + " for non existing player: " + args[1]);
                        } else {
                            this.completeTaskByPlayer(virtualPlayer, taskIndex);
                        }
                    }
                    break;
                case "texture_menu":
                    if (!(commandSender instanceof Player p)) {
                        return false;
                    }

                    TexturedMenuData.Texture var14 = BingoReloaded.getInstance().getTextureData().getTexture("test");
                    Builder var16 = Component.text().color(NamedTextColor.WHITE);
                    if (var14 == null) {
                        return false;
                    }

                    var16.append(Component.translatable("space." + var14.menuOffset()));
                    Inventory inv = Bukkit.createInventory(
                        null,
                        54,
                        var16.append(Component.text("\ue030").append(Component.translatable("space.-" + (var14.textureEnd() + 2))))
                            .append(Component.text("\ue030"))
                            .build()
                    );
                    p.openInventory(inv);
                    break;
                case "menu":
                    if (!(commandSender instanceof Player p)) {
                        return false;
                    }

                    BasicMenu menu = new BasicMenu(this.board, Component.text("Some test menu..."), 6);
                    ItemTemplate cardSizeItem = new ComboBoxButtonAction.Builder("one", new ItemTemplate(Material.WHITE_CONCRETE, Component.text(1)))
                        .addOption("two", new ItemTemplate(Material.YELLOW_CONCRETE, Component.text(2)))
                        .addOption("three", new ItemTemplate(Material.ORANGE_CONCRETE, Component.text(3)))
                        .addOption("four", new ItemTemplate(Material.RED_CONCRETE, Component.text(4)))
                        .addOption("five", new ItemTemplate(Material.PURPLE_CONCRETE, Component.text(5)))
                        .addOption("six", new ItemTemplate(Material.BLUE_CONCRETE, Component.text(6)))
                        .buildItem(12, "three");
                    menu.addItem(cardSizeItem);
                    menu.addAction(new ItemTemplate(11, Material.GOLDEN_APPLE, Component.text("Vibe Check")), a -> {
                        ConsoleMessenger.warn("Vibe incoming");
                        if (cardSizeItem.getAction() instanceof ComboBoxButtonAction comboAction) {
                            ConsoleMessenger.error("VIBE CHECKED: " + comboAction.getSelectedOptionName());
                        }
                    });
                    menu.open(p);
            }

            return true;
        }
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String[] strings) {
        return null;
    }

    void completeTaskByPlayer(BingoParticipant player, int taskIndex) {
        if (player.getSession().isRunning()) {
            Optional<TaskCard> card = player.getCard();
            if (!card.isEmpty() && taskIndex < card.get().getTasks().size()) {
                GameTask task = card.get().getTasks().get(taskIndex);
                task.complete(player, ((BingoGame)player.getSession().phase()).getGameTime());
                BingoTaskProgressCompletedEvent slotEvent = new BingoTaskProgressCompletedEvent(player.getSession(), task);
                Bukkit.getPluginManager().callEvent(slotEvent);
            } else {
                ConsoleMessenger.error("index out of bounds for task list!");
            }
        }
    }
}
