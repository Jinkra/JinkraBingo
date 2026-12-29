package io.github.steaf23.bingoreloaded.data.core;

import io.github.steaf23.bingoreloaded.data.core.tag.TagAdapter;
import io.github.steaf23.bingoreloaded.data.core.tag.TagDataType;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public interface DataStorage {
    Set<String> getKeys();

    void setByte(String var1, byte var2);

    byte getByte(String var1, byte var2);

    void setShort(String var1, short var2);

    short getShort(String var1, short var2);

    void setInt(String var1, int var2);

    int getInt(String var1, int var2);

    void setLong(String var1, long var2);

    long getLong(String var1, long var2);

    void setString(String var1, @NotNull String var2);

    @NotNull
    String getString(String var1, String var2);

    <T> void setList(String var1, TagDataType<T> var2, List<T> var3);

    <T> List<T> getList(String var1, TagDataType<T> var2);

    <T> void setList(String var1, TagAdapter<T, ?> var2, List<T> var3);

    <T> List<T> getList(String var1, TagAdapter<T, ?> var2);

    <T> void setSerializableList(String var1, Class<T> var2, List<T> var3);

    <T> List<T> getSerializableList(String var1, Class<T> var2);

    <T> void setSerializable(String var1, Class<T> var2, T var3);

    @Nullable
    <T> T getSerializable(String var1, Class<T> var2);

    @NotNull
    <T> T getSerializable(String var1, Class<T> var2, T var3);

    void setBoolean(String var1, boolean var2);

    boolean getBoolean(String var1);

    boolean getBoolean(String var1, boolean var2);

    void setFloat(String var1, float var2);

    float getFloat(String var1, float var2);

    void setDouble(String var1, double var2);

    double getDouble(String var1, double var2);

    void setItemStack(String var1, ItemStack var2);

    @NotNull
    ItemStack getItemStack(String var1);

    void setUUID(String var1, UUID var2);

    @Nullable
    UUID getUUID(String var1);

    void setLocation(String var1, @NotNull Location var2);

    @Nullable
    Location getLocation(String var1);

    @NotNull
    Location getLocation(String var1, @NotNull Location var2);

    void setNamespacedKey(String var1, @NotNull NamespacedKey var2);

    @NotNull
    NamespacedKey getNamespacedKey(String var1);

    void setStorage(String var1, DataStorage var2);

    @Nullable
    DataStorage getStorage(String var1);

    void erase(String var1);

    boolean contains(String var1);

    void clear();
}
