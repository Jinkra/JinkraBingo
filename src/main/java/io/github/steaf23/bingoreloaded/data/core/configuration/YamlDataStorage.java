package io.github.steaf23.bingoreloaded.data.core.configuration;

import io.github.steaf23.bingoreloaded.data.core.DataStorage;
import io.github.steaf23.bingoreloaded.data.core.DataStorageSerializerRegistry;
import io.github.steaf23.bingoreloaded.data.core.tag.DataStorageSerializer;
import io.github.steaf23.bingoreloaded.data.core.tag.TagAdapter;
import io.github.steaf23.bingoreloaded.data.core.tag.TagDataType;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class YamlDataStorage implements DataStorage {
    protected ConfigurationSection config;

    YamlDataStorage(ConfigurationSection config) {
        this.config = config;
    }

    YamlDataStorage() {
        this.config = new YamlConfiguration();
    }

    @Override
    public Set<String> getKeys() {
        return this.config.getKeys(false);
    }

    @Override
    public void setByte(String path, byte value) {
        this.config.set(path, value);
    }

    @Override
    public byte getByte(String path, byte def) {
        return (byte)this.config.getInt(path, def);
    }

    @Override
    public void setShort(String path, short value) {
        this.config.set(path, value);
    }

    @Override
    public short getShort(String path, short def) {
        return (short)this.config.getInt(path, def);
    }

    @Override
    public void setInt(String path, int value) {
        this.config.set(path, value);
    }

    @Override
    public int getInt(String path, int def) {
        return this.config.getInt(path, def);
    }

    @Override
    public void setLong(String path, long value) {
        this.config.set(path, value);
    }

    @Override
    public long getLong(String path, long def) {
        return this.config.getLong(path, def);
    }

    @Override
    public void setString(String path, @NotNull String value) {
        this.config.set(path, value);
    }

    @NotNull
    @Override
    public String getString(String path, String def) {
        return this.config.getString(path, def);
    }

    @Override
    public <T> void setList(String path, TagDataType<T> type, List<T> values) {
        this.config.set(path, values);
    }

    @Override
    public <T> List<T> getList(String path, TagDataType<T> dataType) {
        try {
            return (List<T>)this.config.getList(path);
        } catch (ClassCastException var4) {
            return List.of();
        }
    }

    @Override
    public <T> void setList(String path, TagAdapter<T, ?> adapterType, List<T> values) {
        this.config.set(path, values);
    }

    @Override
    public <T> List<T> getList(String path, TagAdapter<T, ?> adapterType) {
        return this.getList(path, (TagDataType<T>)null);
    }

    @Override
    public <T> void setSerializableList(String path, Class<T> dataType, List<T> values) {
        this.config.set(path, values.stream().map(v -> {
            YamlDataStorage storage = new YamlDataStorage();
            DataStorageSerializer<T> serializer = DataStorageSerializerRegistry.getSerializer(dataType);
            if (serializer == null) {
                ConsoleMessenger.bug("No serializer registered for this type of data at path " + path, this);
                return storage.config;
            } else {
                serializer.toDataStorage(storage, (T)v);
                return storage.config;
            }
        }).toList());
    }

    @Override
    public <T> List<T> getSerializableList(String path, Class<T> dataType) {
        DataStorageSerializer<T> serializer = DataStorageSerializerRegistry.getSerializer(dataType);
        if (serializer == null) {
            ConsoleMessenger.bug("No serializer registered for this type of data at path " + path, this);
            return List.of();
        } else {
            return this.config.getList(path, List.of()).stream().map(v -> serializer.fromDataStorage(new YamlDataStorage())).toList();
        }
    }

    @Override
    public <T> void setSerializable(String path, Class<T> classType, T value) {
        YamlDataStorage storage = new YamlDataStorage();
        DataStorageSerializer<T> serializer = DataStorageSerializerRegistry.getSerializer(classType);
        if (serializer == null) {
            ConsoleMessenger.bug("No serializer registered for this type of data at path " + path, this);
        } else {
            serializer.toDataStorage(storage, value);
            this.setStorage(path, storage);
        }
    }

    @Nullable
    @Override
    public <T> T getSerializable(String path, Class<T> classType) {
        return this.getSerializable(path, classType, null);
    }

    @NotNull
    @Override
    public <T> T getSerializable(String path, Class<T> classType, T def) {
        DataStorage serializable = this.getStorage(path);
        if (serializable == null) {
            return def;
        } else {
            DataStorageSerializer<T> serializer = DataStorageSerializerRegistry.getSerializer(classType);
            if (serializer == null) {
                ConsoleMessenger.bug("No serializer registered for this type of data at path " + path, this);
                return def;
            } else {
                T value = serializer.fromDataStorage(serializable);
                return value == null ? def : value;
            }
        }
    }

    @Override
    public void setBoolean(String path, boolean value) {
        this.config.set(path, value);
    }

    @Override
    public boolean getBoolean(String path) {
        return this.config.getBoolean(path);
    }

    @Override
    public boolean getBoolean(String path, boolean def) {
        return this.config.getBoolean(path, def);
    }

    @Override
    public void setFloat(String path, float value) {
        this.config.set(path, value);
    }

    @Override
    public float getFloat(String path, float def) {
        return (float)this.config.getDouble(path, (double)def);
    }

    @Override
    public void setDouble(String path, double value) {
        this.config.set(path, value);
    }

    @Override
    public double getDouble(String path, double def) {
        return this.config.getDouble(path, def);
    }

    @Override
    public void setItemStack(String path, ItemStack value) {
        this.config.set(path, value);
    }

    @NotNull
    @Override
    public ItemStack getItemStack(String path) {
        return this.config.getItemStack(path, new ItemStack(Material.AIR));
    }

    @Override
    public void setUUID(String path, UUID value) {
        this.config.set(path, value.toString());
    }

    @Nullable
    @Override
    public UUID getUUID(String path) {
        String uuidString = this.config.getString(path, "");
        return uuidString.isEmpty() ? null : UUID.fromString(uuidString);
    }

    @Override
    public void setLocation(String path, @NotNull Location value) {
        this.config.set(path, value);
    }

    @Nullable
    @Override
    public Location getLocation(String path) {
        return this.config.getLocation(path);
    }

    @NotNull
    @Override
    public Location getLocation(String path, @NotNull Location def) {
        return this.config.getLocation(path, def);
    }

    @Override
    public void setNamespacedKey(String path, @NotNull NamespacedKey value) {
        this.config.set(path, value);
    }

    @NotNull
    @Override
    public NamespacedKey getNamespacedKey(String path) {
        Object ns = this.config.get(path);
        return ns instanceof NamespacedKey ? (NamespacedKey)ns : new NamespacedKey("", "");
    }

    @Override
    public void setStorage(String path, DataStorage value) {
        if (value instanceof YamlDataStorage yamlDataStorage) {
            this.config.set(path, yamlDataStorage.config);
        } else {
            ConsoleMessenger.bug("Cannot add data storage to file configuration storage, because it is of a different type!", this);
        }
    }

    @Nullable
    @Override
    public DataStorage getStorage(String path) {
        ConfigurationSection section = this.config.getConfigurationSection(path);
        return section == null ? null : new YamlDataStorage(section);
    }

    @Override
    public void erase(String path) {
        this.config.set(path, null);
    }

    @Override
    public boolean contains(String path) {
        return this.config.contains(path);
    }

    @Override
    public void clear() {
        this.config = new YamlConfiguration();
    }

    @NotNull
    public ConfigurationSection getSection() {
        return this.config;
    }

    public void setComment(String forKey, List<String> comments) {
        if (this.config instanceof YamlConfiguration yamlConfig) {
            yamlConfig.setComments(forKey, comments);
        }
    }
}
