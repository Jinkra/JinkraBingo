package io.github.steaf23.bingoreloaded.gui.inventory.card;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.cards.CardSize;
import io.github.steaf23.bingoreloaded.cards.hotswap.HotswapTaskHolder;
import io.github.steaf23.bingoreloaded.data.TexturedMenuData;
import io.github.steaf23.bingoreloaded.gui.inventory.core.TexturedTitleBuilder;
import io.github.steaf23.bingoreloaded.settings.BingoGamemode;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;

public class HotswapTexturedCardMenu extends TexturedCardMenu implements HotswapCardMenu {
    private List<HotswapTaskHolder> taskHolders;

    public HotswapTexturedCardMenu(MenuBoard board, CardSize size) {
        super(board, BingoGamemode.HOTSWAP, size);
    }

    @Override
    public void updateTasks(List<GameTask> tasks) {
        super.updateTasks(this.taskHolders.stream().map(HotswapTaskHolder::getTask).toList());
    }

    @Override
    protected Component buildTitle(BingoGamemode mode, CardSize size) {
        TexturedMenuData textures = BingoReloaded.getInstance().getTextureData();
        TexturedMenuData.Texture cardTexture = null;
        if (size == CardSize.X3) {
            cardTexture = textures.getTexture("hotswap_card_3");
        } else if (size == CardSize.X5) {
            cardTexture = textures.getTexture("hotswap_card_5");
        }

        if (cardTexture == null) {
            return Component.empty();
        } else {
            TexturedTitleBuilder title = new TexturedTitleBuilder().addSpace(cardTexture.menuOffset()).addTexture(cardTexture).resetSpace();
            return title.build();
        }
    }

    @Override
    public CardMenu copy() {
        return new HotswapTexturedCardMenu(this.getMenuBoard(), this.size);
    }

    @Override
    public void updateTaskHolders(List<HotswapTaskHolder> taskHolders) {
        this.taskHolders = taskHolders;
        this.updateTasks(null);
        Map<Integer, TextColor> completedSlots = new HashMap<>();

        for (int i = 0; i < this.tasks.size(); i++) {
            int rawSlot = this.getSlotForTask(i);
            if (this.tasks.get(i).isCompleted()) {
                this.tasks.get(i).getCompletedBy().ifPresent(p -> completedSlots.put(rawSlot, p.getTeam().getColor()));
            }
        }

        Inventory oldInventory = this.getInventory();
        this.setOpenedInventory(
            Bukkit.createInventory(null, 54, this.getStartingTitle().append(SlotBackgroundRenderer.slotCompletedBackground(completedSlots)))
        );
        this.setTaskItems();
        this.addItem(this.getInfo());
        if (oldInventory != null) {
            ArrayList<HumanEntity> viewers = new ArrayList<>(oldInventory.getViewers());
            viewers.forEach(p -> p.openInventory(this.getInventory()));
        }
    }

    @Override
    public void beforeOpening(HumanEntity player) {
    }

    @NotNull
    @Override
    public ItemTemplate getItemFromTask(int taskIndex) {
        ItemTemplate item = this.taskHolders.get(taskIndex).convertToItem();
        if (this.tasks.get(taskIndex).isCompleted()) {
            item.setMaterial(Material.POISONOUS_POTATO);
            item.setCustomModelData(1012);
            item.setGlowing(false);
        }

        return item;
    }
}
