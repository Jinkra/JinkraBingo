package io.github.steaf23.bingoreloaded.item;

import java.util.HashMap;
import java.util.Map;
import org.bukkit.Material;

public class ItemCooldownManager {
    private final Map<Material, Long> cooldownMap = new HashMap<>();

    public void addCooldown(Material material, long cooldownMs) {
        this.cooldownMap.put(material, System.currentTimeMillis() + cooldownMs);
    }

    public long getTimeLeft(Material material) {
        if (!this.cooldownMap.containsKey(material)) {
            return 0L;
        } else {
            long timeLeft = this.cooldownMap.get(material) - System.currentTimeMillis();
            if (timeLeft == 0L) {
                this.cooldownMap.remove(material);
            }

            return timeLeft > 0L ? timeLeft : 0L;
        }
    }

    public boolean isCooldownOver(Material material) {
        return this.getTimeLeft(material) == 0L;
    }

    public void cancelCooldown(Material material) {
        if (this.cooldownMap.containsKey(material)) {
            this.cooldownMap.remove(material);
        }
    }
}
