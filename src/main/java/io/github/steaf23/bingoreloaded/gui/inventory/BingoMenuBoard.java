package io.github.steaf23.bingoreloaded.gui.inventory;

import io.github.steaf23.bingoreloaded.event.PlayerLeftSessionWorldEvent;
import io.github.steaf23.playerdisplay.inventory.Menu;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import java.util.function.Function;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.inventory.InventoryClickEvent;

public class BingoMenuBoard extends MenuBoard {
    private Function<HumanEntity, Boolean> playerPredicate = player -> false;

    public void setPlayerOpenPredicate(Function<HumanEntity, Boolean> playerPredicate) {
        this.playerPredicate = playerPredicate;
    }

    @EventHandler
    @Override
    public void handleInventoryClick(InventoryClickEvent event) {
        if (this.playerPredicate.apply(event.getWhoClicked())) {
            super.handleInventoryClick(event);
        }
    }

    @Override
    public void open(Menu menu, HumanEntity player) {
        if (this.playerPredicate.apply(player)) {
            super.open(menu, player);
        }
    }

    @Override
    public void close(Menu menu, HumanEntity player) {
        if (this.playerPredicate.apply(player)) {
            super.close(menu, player);
        }
    }

    @Override
    public void closeAll(HumanEntity player) {
        if (this.playerPredicate.apply(player)) {
            super.closeAll(player);
        }
    }

    @EventHandler
    public void handlePlayerLeft(PlayerLeftSessionWorldEvent event) {
        if (this.activeMenus.containsKey(event.getPlayer().getUniqueId())) {
            this.closeAll(event.getPlayer());
        }
    }
}
