package io.github.steaf23.bingoreloaded.data.core.configuration;

import io.github.steaf23.bingoreloaded.data.core.DataAccessor;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.file.Paths;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public class YamlDataAccessor extends YamlDataStorage implements DataAccessor {
    private final JavaPlugin plugin;
    private final String location;

    public YamlDataAccessor(JavaPlugin plugin, String location) {
        super(new YamlConfiguration());
        this.plugin = plugin;
        this.location = location;
    }

    @Override
    public String getLocation() {
        return this.location;
    }

    @Override
    public String getFileExtension() {
        return ".yml";
    }

    @Override
    public void load() {
        File file = new File(this.plugin.getDataFolder(), this.getLocation() + this.getFileExtension());
        if (!file.exists()) {
            this.plugin.saveResource(Paths.get(this.getLocation() + this.getFileExtension()).toString(), false);
        }

        this.config = YamlConfiguration.loadConfiguration(file);
        InputStream stream = this.plugin.getResource(this.getLocation() + this.getFileExtension());
        if (stream != null) {
            YamlConfiguration defaultValues = YamlConfiguration.loadConfiguration(new InputStreamReader(stream));
            ((YamlConfiguration)this.config).setDefaults(defaultValues);
        }
    }

    @Override
    public void saveChanges() {
        if (this.config != null) {
            try {
                ((YamlConfiguration)this.config).save(new File(this.plugin.getDataFolder(), this.getLocation() + this.getFileExtension()));
            } catch (IOException var2) {
                ConsoleMessenger.log(var2.getMessage());
            }
        }
    }
}
