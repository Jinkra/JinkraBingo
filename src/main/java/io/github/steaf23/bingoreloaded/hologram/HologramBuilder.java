package io.github.steaf23.bingoreloaded.hologram;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;
import org.bukkit.Location;

public class HologramBuilder {
    private Location location;
    private final List<String> lines = new ArrayList<>();
    private String id = "";
    private final HologramManager manager;

    public HologramBuilder(HologramManager manager) {
        this.manager = manager;
        this.location = null;
    }

    @Nullable
    public Hologram create() {
        return !this.id.isEmpty() && this.location != null && !this.lines.isEmpty()
            ? this.manager.create(this.id, this.location, this.lines.toArray(new String[0]))
            : null;
    }

    public HologramBuilder withLocation(Location location) {
        this.location = location;
        return this;
    }

    public HologramBuilder withId(String id) {
        this.id = id;
        return this;
    }

    public HologramBuilder addLine(int index, String text) {
        this.lines.add(index, text);
        return this;
    }

    public HologramBuilder addLine(String text) {
        this.lines.add(text);
        return this;
    }

    public HologramBuilder addLines(String... lines) {
        Collections.addAll(this.lines, lines);
        return this;
    }
}
