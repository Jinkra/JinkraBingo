package io.github.steaf23.bingoreloaded.data;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.data.core.DataAccessor;
import io.github.steaf23.bingoreloaded.settings.CustomKit;
import io.github.steaf23.bingoreloaded.settings.PlayerKit;
import javax.annotation.Nullable;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

public class CustomKitData {
    private final DataAccessor data = BingoReloaded.getDataAccessor("data/kits");

    public boolean assignCustomKit(Component kitName, PlayerKit slot, Player commandSender) {
        if (this.data.contains(slot.configName)) {
            return false;
        } else {
            this.data.setSerializable(slot.configName, CustomKit.class, CustomKit.fromPlayerInventory(commandSender, kitName, slot));
            this.data.saveChanges();
            return true;
        }
    }

    public boolean removeCustomKit(PlayerKit slot) {
        if (!this.data.contains(slot.configName)) {
            return false;
        } else {
            this.data.erase(slot.configName);
            this.data.saveChanges();
            return true;
        }
    }

    @Nullable
    public CustomKit getCustomKit(PlayerKit slot) {
        return this.data.getSerializable(slot.configName, CustomKit.class);
    }
}
