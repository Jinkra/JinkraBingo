package io.github.steaf23.bingoreloaded.hologram;

import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.entity.Player;

@Deprecated
public class HologramPlacer {
    private final HologramManager manager;
    private final Map<Location, String> placedHolograms;

    public HologramPlacer(HologramManager manager) {
        this.manager = manager;
        this.placedHolograms = new HashMap<>();
    }

    private void placeHologram(HologramBuilder builder, Location targetLocation) {
        this.placedHolograms.put(targetLocation, "placer_gram0");
        this.manager.create("placer_gram0", targetLocation.add(0.0, 1.0, 0.0), "");
    }

    private void removeHologram(Location targetLocation) {
        if (this.placedHolograms.containsKey(targetLocation)) {
            this.manager.destroy(this.placedHolograms.get(targetLocation));
            this.placedHolograms.remove(targetLocation);
        }
    }

    private void selectHologram(Player player) {
        Consumer<String> result = hologram -> ConsoleMessenger.log("test hologram");
    }
}
