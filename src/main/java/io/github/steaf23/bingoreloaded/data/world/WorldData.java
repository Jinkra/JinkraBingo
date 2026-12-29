package io.github.steaf23.bingoreloaded.data.world;

import io.github.steaf23.bingoreloaded.data.core.helper.ResourceFileHelper;
import io.github.steaf23.bingoreloaded.util.CustomWorldCreator;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.io.File;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.World.Environment;
import org.bukkit.plugin.java.JavaPlugin;
import org.codehaus.plexus.util.FileUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class WorldData {
    private final JavaPlugin plugin;

    public WorldData(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean clearWorlds() {
        String worldFolder = getWorldsFolder(this.plugin);
        File worldsFolderDir = FileUtils.getFile(worldFolder);
        if (!worldsFolderDir.exists() && !worldsFolderDir.mkdirs()) {
            return false;
        } else {
            int removeCount = 0;

            for (File f : worldsFolderDir.listFiles(File::isDirectory)) {
                if (!f.equals(worldsFolderDir)) {
                    String worldName = f.getName();
                    if (destroyWorld(this.plugin, worldName)) {
                        removeCount++;
                    }
                }
            }

            ConsoleMessenger.log(Component.text("Removed " + removeCount + " bingo worlds on startup").color(NamedTextColor.LIGHT_PURPLE));
            return true;
        }
    }

    public WorldGroup createWorldGroup(String worldName) {
        World overworld = CustomWorldCreator.createWorld(this.plugin, worldName);
        if (overworld == null) {
            overworld = createWorld(this.plugin, worldName, Environment.NORMAL);
        }

        World nether = createWorld(this.plugin, worldName + "_nether", Environment.NETHER);
        World end = createWorld(this.plugin, worldName + "_the_end", Environment.THE_END);
        return new WorldGroup(worldName, overworld.getUID(), nether.getUID(), end.getUID());
    }

    @Nullable
    public WorldGroup getWorldGroup(String worldName) {
        World overworld = Bukkit.getWorld(getWorldsFolder(this.plugin) + worldName);
        World nether = Bukkit.getWorld(getWorldsFolder(this.plugin) + worldName + "_nether");
        World theEnd = Bukkit.getWorld(getWorldsFolder(this.plugin) + worldName + "_the_end");
        if (overworld == null) {
            ConsoleMessenger.error("Could not fetch world group; " + worldName + " does not exist. Make sure the world exists and reload the plugin.");
            return null;
        } else if (nether == null) {
            ConsoleMessenger.error("Could not fetch world group; " + worldName + "_nether does not exist. Make sure the world exists and reload the plugin.");
            return null;
        } else if (theEnd == null) {
            ConsoleMessenger.error("Could not fetch world group; " + worldName + "_the_end does not exist. Make sure the world exists and reload the plugin.");
            return null;
        } else {
            return new WorldGroup(worldName, overworld.getUID(), nether.getUID(), theEnd.getUID());
        }
    }

    public boolean destroyWorldGroup(@NotNull WorldGroup worldGroup) {
        boolean success = destroyWorld(this.plugin, worldGroup.worldName());
        success = success && destroyWorld(this.plugin, worldGroup.worldName() + "_nether");
        return success && destroyWorld(this.plugin, worldGroup.worldName() + "_the_end");
    }

    private static String getWorldsFolder(JavaPlugin plugin) {
        return plugin.getDataFolder().getPath().replace("\\", "/") + "/worlds/";
    }

    private static World createWorld(@NotNull JavaPlugin plugin, String worldName, Environment environment) {
        String worldFolder = getWorldsFolder(plugin);
        WorldCreator creator = new WorldCreator(worldFolder + worldName);
        creator.environment(environment);
        return Bukkit.createWorld(creator);
    }

    private static boolean destroyWorld(@NotNull JavaPlugin plugin, String worldName) {
        String worldsFolder = getWorldsFolder(plugin);
        World bukkitWorld = Bukkit.getWorld(worldsFolder + worldName);
        if (bukkitWorld == null) {
            if (!ResourceFileHelper.deleteFolderRecurse(worldsFolder + worldName)) {
                ConsoleMessenger.bug(
                    "Could not remove folder for "
                        + worldName
                        + ", cannot find the folder of this world (it might already be removed) or the folder could not be accessed",
                    plugin
                );
            }

            return false;
        } else {
            UUID worldId = bukkitWorld.getUID();
            boolean worldUnloaded = Bukkit.unloadWorld(bukkitWorld, false);
            World unloadedWorld = Bukkit.getWorld(worldId);
            boolean stillLoaded = unloadedWorld != null || !worldUnloaded;
            if (stillLoaded) {
                ConsoleMessenger.error("Could not remove " + worldName + ", world could not be unloaded (Maybe there are still players present?).");
                return false;
            } else {
                if (!ResourceFileHelper.deleteFolderRecurse(worldsFolder + worldName)) {
                    ConsoleMessenger.bug(
                        "Could not remove folder for "
                            + worldName
                            + ", cannot find the folder of this world (it might already be removed) or the folder could not be accessed",
                        plugin
                    );
                }

                return true;
            }
        }
    }
}
