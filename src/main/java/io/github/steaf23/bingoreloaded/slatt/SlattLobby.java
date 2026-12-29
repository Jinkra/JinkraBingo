package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.bingoreloaded.data.config.BingoConfigurationData;
import io.github.steaf23.bingoreloaded.data.config.BingoOptions;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/** 等待区的位置。坐标只对配置里的等待区世界有效，别的世界里那个点可能在半空或地下。 */
public final class SlattLobby {
    private SlattLobby() {
    }

    @Nullable
    public static Location location(BingoConfigurationData config) {
        String name = config.getOptionValue(BingoOptions.SLATT_LOBBY_WORLD);
        World world = name == null ? null : Bukkit.getWorld(name);
        return world == null ? null : new Location(world, -35.0, 142.0, -50.0);
    }

    /** 躺尸状态传送不了，还会卡住世界卸载，所以先复活。 */
    public static void send(Player player, @Nullable Location to) {
        if (to != null) {
            if (player.isDead()) {
                player.spigot().respawn();
            }

            player.teleport(to);
        }
    }
}
