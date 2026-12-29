package io.github.steaf23.bingoreloaded.data;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.data.core.DataAccessor;
import io.github.steaf23.bingoreloaded.settings.BingoSettings;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;

public class BingoSettingsData {
    private final DataAccessor data = BingoReloaded.getDataAccessor("data/presets");

    @Nullable
    public BingoSettings getSettings(String name) {
        if (name.equals("default")) {
            ConsoleMessenger.error("Cannot load settings named 'default'.");
            return null;
        } else if (this.data.contains("presets." + name)) {
            return this.data.getSerializable("presets." + name, BingoSettings.class);
        } else {
            return !this.getDefaultSettingsName().isEmpty() ? this.data.getSerializable("presets." + this.getDefaultSettingsName(), BingoSettings.class) : null;
        }
    }

    public void saveSettings(String name, BingoSettings settings) {
        if (name.equals("default")) {
            ConsoleMessenger.error("Cannot use name 'default'.");
        } else {
            if (this.data.contains("presets." + name)) {
                ConsoleMessenger.log("Overwritten saved preset '" + name + "' with current settings");
                this.data.erase("presets." + name);
            } else {
                ConsoleMessenger.log("Saved preset '" + name + "'");
            }

            this.data.setSerializable("presets." + name, BingoSettings.class, settings);
            this.data.saveChanges();
        }
    }

    public void removeSettings(String name) {
        if (name.equals("default_settings")) {
            ConsoleMessenger.error("Cannot remove default settings!");
        } else {
            if (name.equals(this.getDefaultSettingsName())) {
                this.setDefaultSettings("default_settings");
            }

            ConsoleMessenger.log("Removed preset '" + name + "'");
            this.data.erase("presets." + name);
            this.data.saveChanges();
        }
    }

    public String getDefaultSettingsName() {
        return this.data.getString("default", "");
    }

    @Nullable
    public BingoSettings getDefaultSettings() {
        if (!this.data.contains("default")) {
            return null;
        } else {
            String defaultSettingsName = this.getDefaultSettingsName();
            return this.getSettings(defaultSettingsName);
        }
    }

    public void setDefaultSettings(String name) {
        this.data.setString("default", name);
        this.data.saveChanges();
    }

    public Set<String> getPresetNames() {
        return new HashSet<>(this.data.getStorage("presets").getKeys());
    }
}
