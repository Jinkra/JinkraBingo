package io.github.steaf23.bingoreloaded.hologram;

import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.EntityType;

public class HologramLine {
    private final ArmorStand stand;
    private int lineNumber;
    private Location hologramLocation;

    public HologramLine(Location location, String line, int lineNumber) {
        this.stand = (ArmorStand)location.getWorld().spawnEntity(location, EntityType.ARMOR_STAND);
        this.stand.setGravity(false);
        this.stand.setVisible(false);
        this.stand.setCustomNameVisible(true);
        this.stand.customName(Component.text(line));
        this.stand.setBasePlate(false);
        this.lineNumber = lineNumber;
        this.hologramLocation = location;
    }

    public void move(Location newLocation) {
        this.hologramLocation = newLocation;
        this.updateLocation();
    }

    public void setLineNumber(int lineNr) {
        this.lineNumber = lineNr;
        this.updateLocation();
    }

    public void setText(Component newText) {
        this.stand.customName(newText);
    }

    public void remove() {
        this.stand.remove();
    }

    private void updateLocation() {
        Location newLocation = this.hologramLocation.clone().add(0.0, 0.25 * (double)this.lineNumber, 0.0);
        if (!newLocation.equals(this.stand.getLocation())) {
            this.stand.teleport(newLocation);
        }
    }
}
