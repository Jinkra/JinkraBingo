package io.github.steaf23.bingoreloaded.hologram;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;

public class Hologram {
    private final List<HologramLine> lines = new ArrayList<>();

    public Hologram(Location location, String... lines) {
        for (String line : lines) {
            this.addLine(location, line);
        }
    }

    public void addLine(Location location, String line) {
        this.lines.add(new HologramLine(location, line, this.lines.size()));
        this.updateLineHeights();
    }

    public void insertLine(Location location, String line, int index) {
        this.lines.add(index, new HologramLine(location, line, index));
        this.updateLineHeights();
    }

    public void updateLineHeights() {
        for (int i = 0; i < this.lines.size(); i++) {
            this.lines.get(i).setLineNumber(this.lines.size() - i);
        }
    }

    public void destroy() {
        for (HologramLine line : this.lines) {
            line.remove();
        }
    }
}
