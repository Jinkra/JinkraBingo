package io.github.steaf23.bingoreloaded.slatt;

import org.bukkit.Location;
import org.bukkit.World;

public final class SlattSpawns {
    public static final int SPACING_CHUNKS = 9;
    public static final int SPACING_BLOCKS = 144;

    private SlattSpawns() {
    }

    public static Location spawnFor(Location center, int teamIndex) {
        World world = center.getWorld();
        int half = 72;
        int signX = (teamIndex & 1) == 0 ? -1 : 1;
        int signZ = (teamIndex & 2) == 0 ? -1 : 1;
        int x = center.getBlockX() + signX * half;
        int z = center.getBlockZ() + signZ * half;
        return new Location(world, (double)x, (double)world.getHighestBlockYAt(x, z), (double)z);
    }
}
