package io.github.steaf23.bingoreloaded.data;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.data.core.DataAccessor;
import io.github.steaf23.bingoreloaded.data.core.helper.SerializablePlayer;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class PlayerSerializationData {
    private final DataAccessor data = BingoReloaded.getDataAccessor("data/players");

    public void savePlayer(@NotNull SerializablePlayer player, boolean overwriteExisting) {
        if (!this.data.contains(player.playerId.toString()) || overwriteExisting) {
            this.data.setSerializable(player.playerId.toString(), SerializablePlayer.class, player);
            this.data.saveChanges();
        }
    }

    @Nullable
    public SerializablePlayer loadPlayer(Player player) {
        if (!this.data.contains(player.getUniqueId().toString())) {
            return null;
        } else {
            SerializablePlayer playerData = this.data.getSerializable(player.getUniqueId().toString(), SerializablePlayer.class);
            if (playerData == null) {
                return null;
            } else {
                this.data.erase(player.getUniqueId().toString());
                this.data.saveChanges();
                playerData.apply(player);
                return playerData;
            }
        }
    }

    public void removePlayer(UUID playerId) {
        this.data.erase(playerId.toString());
        this.data.saveChanges();
    }
}
