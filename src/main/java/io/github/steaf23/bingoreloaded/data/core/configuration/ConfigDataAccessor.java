package io.github.steaf23.bingoreloaded.data.core.configuration;

import io.github.steaf23.bingoreloaded.data.core.DataAccessor;
import org.bukkit.plugin.java.JavaPlugin;

public class ConfigDataAccessor extends YamlDataStorage implements DataAccessor {
    private final JavaPlugin plugin;

    public ConfigDataAccessor(JavaPlugin plugin) {
        super(plugin.getConfig());
        this.plugin = plugin;
    }

    @Override
    public String getLocation() {
        return "";
    }

    @Override
    public String getFileExtension() {
        return ".yml";
    }

    @Override
    public void load() {
        this.plugin.reloadConfig();
        this.config = this.plugin.getConfig();
    }

    @Override
    public void saveChanges() {
        this.plugin.saveConfig();
    }
}
