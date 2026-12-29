package io.github.steaf23.bingoreloaded.gui.inventory.card;

import io.github.steaf23.bingoreloaded.cards.CardSize;
import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.gameloop.phase.BingoGame;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.settings.BingoGamemode;
import io.github.steaf23.bingoreloaded.slatt.SlattScoring;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import io.github.steaf23.bingoreloaded.tasks.data.ItemTask;
import io.github.steaf23.bingoreloaded.util.timer.GameTimer;
import io.github.steaf23.playerdisplay.inventory.BasicMenu;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import io.github.steaf23.playerdisplay.inventory.item.action.MenuAction;
import io.github.steaf23.playerdisplay.util.MultilineComponent;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class GenericCardMenu extends BasicMenu implements CardMenu {
    protected final CardSize size;
    protected final BingoGamemode mode;
    protected List<GameTask> tasks;
    @Nullable
    private SlattScoring scoring;
    @Nullable
    private BingoSession session;

    public GenericCardMenu(MenuBoard menuBoard, BingoGamemode mode, CardSize cardSize) {
        super(menuBoard, BingoMessage.CARD_TITLE.asPhrase(), cardSize.size);
        this.size = cardSize;
        this.mode = mode;
        this.tasks = new ArrayList<>();
        this.setMaxStackSizeOverride(64);
    }

    public void setSlattContext(@Nullable SlattScoring scoring, @Nullable BingoSession session) {
        this.scoring = scoring;
        this.session = session;
    }

    @Override
    public void updateTasks(List<GameTask> tasks) {
        this.tasks = tasks;

        for (int i = 0; i < tasks.size(); i++) {
            this.addItem(this.getItemFromTask(i).setSlot(this.size.getCardInventorySlot(i)));
        }
    }

    @Override
    public CardMenu copy() {
        GenericCardMenu copy = new GenericCardMenu(this.getMenuBoard(), this.mode, this.size);
        copy.setSlattContext(this.scoring, this.session);
        return copy;
    }

    @NotNull
    public ItemTemplate getItemFromTask(int taskIndex) {
        GameTask task = this.tasks.get(taskIndex);
        ItemTemplate item = task.toItem();
        if (this.scoring != null && task.type == GameTask.TaskType.ITEM) {
            Material itemMaterial = ((ItemTask)task.data).material();
            BingoTeam holderTeam = this.findItemHolder(itemMaterial);
            BingoTeam myTeam = this.findCompletedTeam(task);
            Component holderLine = null;
            if (task.isCompleted()) {
                if (holderTeam != null && holderTeam.equals(myTeam)) {
                    item.setMaterial(Material.BARRIER);
                    holderLine = ((TextComponent)Component.text("持有: ").color(NamedTextColor.GRAY)).append(myTeam.getColoredName());
                } else {
                    item.setMaterial(itemMaterial);
                    if (holderTeam == null) {
                        holderLine = Component.text("持有: 暂无队伍持有（已丢失）").color(NamedTextColor.GRAY);
                        long gameTime = this.getCurrentGameTime();
                        Long lossTime = this.scoring.getLossTime(myTeam, itemMaterial);
                        String timeString = GameTimer.getTimeAsString(lossTime != null ? lossTime : gameTime);
                        Component lostLore = ((TextComponent)Component.text("于 " + timeString + " 丢失").color(NamedTextColor.RED))
                            .decoration(TextDecoration.ITALIC, false);
                        item.addDescription("lore", 0, lostLore);
                    } else {
                        holderLine = ((TextComponent)Component.text("持有: ").color(NamedTextColor.GRAY)).append(holderTeam.getColoredName());
                    }
                }
            } else if (holderTeam != null) {
                holderLine = ((TextComponent)Component.text("持有: ").color(NamedTextColor.GRAY)).append(holderTeam.getColoredName());
            }

            if (holderLine != null) {
                item.addDescription("slatt_holder", 100, holderLine);
                final Component finalHolderLine = holderLine;
                final MenuAction originalAction = item.getAction();
                item.setAction(new MenuAction() {
                    @Override
                    public void use(MenuAction.ActionArguments arguments) {
                        if (originalAction != null) {
                            originalAction.use(arguments);
                        }

                        arguments.player().sendMessage(finalHolderLine);
                    }
                });
            }
        }

        return item;
    }

    @Nullable
    private BingoTeam findCompletedTeam(GameTask task) {
        return task.getCompletedBy().map(p -> p.getTeam()).orElse(null);
    }

    private long getCurrentGameTime() {
        return this.session != null && this.session.isRunning() && this.session.phase() instanceof BingoGame game ? game.getGameTime() : 0L;
    }

    @Nullable
    private BingoTeam findItemHolder(Material material) {
        if (this.session != null && this.scoring != null) {
            for (BingoTeam team : this.session.teamManager.getActiveTeams().getTeams()) {
                if (this.scoring.isHolding(team, material)) {
                    return team;
                }
            }

            return null;
        } else {
            return null;
        }
    }

    @Override
    public void setInfo(Component name, Component... description) {
        ItemTemplate info = new ItemTemplate(
            0,
            Material.MAP,
            name.decorate(TextDecoration.BOLD).color(this.mode.getColor()),
            MultilineComponent.from(NamedTextColor.YELLOW, TextDecoration.ITALIC, description)
        );
        this.addItem(info);
    }

    @Override
    public void beforeOpening(HumanEntity player) {
        for (int i = 0; i < this.tasks.size(); i++) {
            this.addItem(this.getItemFromTask(i).setSlot(this.size.getCardInventorySlot(i)));
        }
    }
}
