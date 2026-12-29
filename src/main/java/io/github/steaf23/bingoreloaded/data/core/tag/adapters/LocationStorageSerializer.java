package io.github.steaf23.bingoreloaded.data.core.tag.adapters;

import io.github.steaf23.bingoreloaded.data.core.DataStorage;
import io.github.steaf23.bingoreloaded.data.core.tag.DataStorageSerializer;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;

public class LocationStorageSerializer implements DataStorageSerializer<Location> {
    public void toDataStorage(@NotNull DataStorage storage, @NotNull Location value) {
        storage.setUUID("world", value.getWorld().getUID());
        storage.setDouble("x", value.getX());
        storage.setDouble("y", value.getY());
        storage.setDouble("z", value.getZ());
        storage.setFloat("yaw", value.getYaw());
        storage.setFloat("pitch", value.getPitch());
    }

    public Location fromDataStorage(@NotNull DataStorage storage) {
        UUID id = storage.getUUID("world");
        if (id == null) {
            return null;
        } else {
            World world = Bukkit.getWorld(id);
            if (world == null) {
                return null;
            } else {
                double x = storage.getDouble("x", 0.0);
                double y = storage.getDouble("y", 0.0);
                double z = storage.getDouble("z", 0.0);
                float yaw = storage.getFloat("yaw", 0.0F);
                float pitch = storage.getFloat("pitch", 0.0F);
                return new Location(world, x, y, z, yaw, pitch);
            }
        }
    }
}
