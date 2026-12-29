package io.github.steaf23.bingoreloaded.hologram;

import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.Location;

public class HologramManager {
    private final Map<String, Hologram> holograms = new HashMap<>();

    public Hologram create(String id, Location location, String... lines) {
        if (this.holograms.containsKey(id)) {
            ConsoleMessenger.warn("Hologram with id " + id + " already exists");
            return this.holograms.get(id);
        } else {
            Hologram holo = new Hologram(location, lines);
            this.holograms.put(id, holo);
            return holo;
        }
    }

    public void destroy(String id) {
        if (this.holograms.containsKey(id)) {
            this.holograms.get(id).destroy();
            this.holograms.remove(id);
        } else {
            ConsoleMessenger.warn("Hologram with id " + id + " does not exist");
        }
    }
}
