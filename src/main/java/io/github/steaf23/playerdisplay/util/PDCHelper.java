package io.github.steaf23.playerdisplay.util;

import io.github.steaf23.playerdisplay.PlayerDisplay;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.Nullable;

public class PDCHelper {
    public static NamespacedKey createKey(String key) {
        return new NamespacedKey(PlayerDisplay.getPlugin(), key);
    }

    public static PersistentDataContainer addStringToPdc(PersistentDataContainer pdc, String key, @Nullable String value) {
        if (key == null) {
            return pdc;
        } else {
            if (value == null) {
                pdc.remove(createKey("item." + key));
            } else {
                pdc.set(createKey("item." + key), PersistentDataType.STRING, value);
            }

            return pdc;
        }
    }

    public static String getStringFromPdc(PersistentDataContainer pdc, String key) {
        return pdc.getOrDefault(createKey("item." + key), PersistentDataType.STRING, "");
    }
}
