package io.github.steaf23.bingoreloaded.data.core.tag;

import io.github.steaf23.bingoreloaded.data.core.DataStorage;
import io.github.steaf23.bingoreloaded.data.core.DataStorageSerializerRegistry;
import io.github.steaf23.bingoreloaded.data.core.node.NodeLikeData;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class TagDataStorage implements DataStorage {
    private Tag.CompoundTag root;

    public TagDataStorage() {
        this(new Tag.CompoundTag(new TagTree()));
    }

    public TagDataStorage(Tag.CompoundTag rootTag) {
        this.root = rootTag;
    }

    public TagDataStorage(TagTree tree) {
        this.root = new Tag.CompoundTag(tree);
    }

    @Override
    public Set<String> getKeys() {
        return this.root.getValue().getKeys();
    }

    @Override
    public void setByte(String path, byte value) {
        this.set(path, TagDataType.BYTE.createTag(value));
    }

    @Override
    public byte getByte(String path, byte def) {
        Tag<?> tag = this.get(path);
        return tag != null && tag.getType() == TagDataType.BYTE ? (Byte)tag.getValue() : def;
    }

    @Override
    public void setShort(String path, short value) {
        this.set(path, TagDataType.SHORT.createTag(value));
    }

    @Override
    public short getShort(String path, short def) {
        Tag<?> tag = this.get(path);
        return tag != null && tag.getType() == TagDataType.SHORT ? (Short)tag.getValue() : def;
    }

    @Override
    public void setInt(String path, int value) {
        this.set(path, new Tag.IntegerTag(value));
    }

    @Override
    public int getInt(String path, int def) {
        Tag<?> tag = this.get(path);
        return tag != null && tag.getType() == TagDataType.INT ? (Integer)tag.getValue() : def;
    }

    @Override
    public void setLong(String path, long value) {
        this.set(path, TagDataType.LONG.createTag(value));
    }

    @Override
    public long getLong(String path, long def) {
        Tag<?> tag = this.get(path);
        return tag != null && tag.getType() == TagDataType.LONG ? (Long)tag.getValue() : def;
    }

    @Override
    public void setString(String path, @NotNull String value) {
        this.set(path, TagDataType.STRING.createTag(value));
    }

    @NotNull
    @Override
    public String getString(String path, String def) {
        Tag<?> tag = this.get(path);
        return tag != null && tag.getType() == TagDataType.STRING ? (String)tag.getValue() : def;
    }

    @Override
    public <T> void setList(String path, TagDataType<T> type, List<T> values) {
        if (type == TagDataType.BYTE) {
            byte[] bytes = new byte[values.size()];
            int i = 0;

            for (T value : values) {
                bytes[i] = (Byte)value;
                i++;
            }

            this.set(path, new Tag.ByteArrayTag(bytes));
        } else if (type == TagDataType.INT) {
            int[] ints = new int[values.size()];
            int i = 0;

            for (T value : values) {
                ints[i] = (Integer)value;
                i++;
            }

            this.set(path, new Tag.IntegerArrayTag(ints));
        } else if (type == TagDataType.LONG) {
            long[] longs = new long[values.size()];
            int i = 0;

            for (T value : values) {
                longs[i] = (Long)value;
                i++;
            }

            this.set(path, new Tag.LongArrayTag(longs));
        } else {
            TagList tags = new TagList();

            for (T v : values) {
                tags.addTag(type.createTag(v));
            }

            this.set(path, TagDataType.LIST.createTag(tags));
        }
    }

    @Override
    public <T> List<T> getList(String path, TagDataType<T> dataType) {
        Tag<?> tag = this.get(path);
        if (tag == null) {
            return List.of();
        } else if (tag.getType() == TagDataType.LIST) {
            TagList tagList = (TagList)tag.getValue();
            return tagList.getList(dataType);
        } else if (tag.getType() == TagDataType.BYTE_ARRAY) {
            if (!(tag instanceof Tag.ByteArrayTag arrTag)) {
                return List.of();
            } else {
                List<T> result = new ArrayList<>();
                
                for (Byte t : arrTag.getValue()) {
                    result.add((T)t);
                }

                return result;
            }
        } else if (tag.getType() == TagDataType.INT_ARRAY) {
            if (!(tag instanceof Tag.IntegerArrayTag arrTag)) {
                return List.of();
            } else {
                List<T> result = new ArrayList<>();
                
                for (Integer t : arrTag.getValue()) {
                    result.add((T)t);
                }

                return result;
            }
        } else if (tag.getType() != TagDataType.LONG_ARRAY) {
            return List.of();
        } else if (!(tag instanceof Tag.LongArrayTag arrTag)) {
            return List.of();
        } else {
            List<T> result = new ArrayList<>();
            
            for (Long t : arrTag.getValue()) {
                result.add((T)t);
            }

            return result;
        }
    }

    @Override
    public <T> void setList(String path, TagAdapter<T, ?> adapterType, List<T> values) {
        if (adapterType.getBaseType() == TagDataType.BYTE) {
            byte[] bytes = new byte[values.size()];
            int i = 0;

            for (T value : values) {
                bytes[i] = (Byte)adapterType.toTag(value).getValue();
                i++;
            }

            this.set(path, TagDataType.BYTE_ARRAY.createTag(bytes));
        } else if (adapterType.getBaseType() == TagDataType.INT) {
            int[] ints = new int[values.size()];
            int i = 0;

            for (T value : values) {
                ints[i] = (Integer)adapterType.toTag(value).getValue();
                i++;
            }

            this.set(path, TagDataType.INT_ARRAY.createTag(ints));
        } else if (adapterType.getBaseType() == TagDataType.LONG) {
            long[] longs = new long[values.size()];
            int i = 0;

            for (T value : values) {
                longs[i] = (long)((Integer)adapterType.toTag(value).getValue()).intValue();
                i++;
            }

            this.set(path, TagDataType.LONG_ARRAY.createTag(longs));
        } else {
            TagList tags = new TagList();

            for (T v : values) {
                tags.addTag(adapterType.toTag(v));
            }

            this.set(path, TagDataType.LIST.createTag(tags));
        }
    }

    @Override
    public <T> List<T> getList(String path, TagAdapter<T, ?> adapterType) {
        Tag<?> tag = this.get(path);
        if (tag == null) {
            return List.of();
        } else if (tag.getType() == TagDataType.LIST) {
            TagList tagList = (TagList)tag.getValue();
            return tagList.getTags().stream().map(adapterType::fromTagOrNull).toList();
        } else if (tag.getType() == TagDataType.BYTE_ARRAY) {
            byte[] values = (byte[])tag.getValue();
            List<T> result = new ArrayList<>();

            for (byte v : values) {
                result.add(adapterType.fromTagOrNull(new Tag.ByteTag(v)));
            }

            return result;
        } else if (tag.getType() == TagDataType.INT_ARRAY) {
            int[] values = (int[])tag.getValue();
            List<T> result = new ArrayList<>();

            for (int v : values) {
                result.add(adapterType.fromTagOrNull(new Tag.IntegerTag(v)));
            }

            return result;
        } else if (tag.getType() != TagDataType.LONG_ARRAY) {
            return List.of();
        } else {
            long[] values = (long[])tag.getValue();
            List<T> result = new ArrayList<>();

            for (long v : values) {
                result.add(adapterType.fromTagOrNull(new Tag.LongTag(v)));
            }

            return result;
        }
    }

    @Override
    public <T> void setSerializableList(String path, Class<T> classType, List<T> values) {
        this.setList(path, TagDataType.COMPOUND, values.stream().map(v -> {
            TagDataStorage storage = new TagDataStorage();
            DataStorageSerializer<T> serializer = DataStorageSerializerRegistry.getSerializer(classType);
            if (serializer == null) {
                return storage.root.getValue();
            } else {
                serializer.toDataStorage(storage, (T)v);
                return storage.root.getValue();
            }
        }).toList());
    }

    @Override
    public <T> List<T> getSerializableList(String path, Class<T> classType) {
        DataStorageSerializer<T> serializer = DataStorageSerializerRegistry.getSerializer(classType);
        if (serializer == null) {
            ConsoleMessenger.bug("No serializer registered for this type of data at path " + path, this);
            return List.of();
        } else {
            return this.getList(path, TagDataType.COMPOUND).stream().map(v -> serializer.fromDataStorage(new TagDataStorage(new Tag.CompoundTag(v)))).toList();
        }
    }

    @Override
    public <T> void setSerializable(String path, Class<T> classType, T value) {
        TagDataStorage storage = new TagDataStorage();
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
        this.set(path, TagDataType.BOOLEAN.toTag(value));
    }

    @Override
    public boolean getBoolean(String path) {
        Boolean bool = TagDataType.BOOLEAN.fromTagOrNull(this.get(path));
        return bool != null ? bool : false;
    }

    @Override
    public boolean getBoolean(String path, boolean def) {
        Boolean bool = TagDataType.BOOLEAN.fromTagOrNull(this.get(path));
        return bool != null ? bool : def;
    }

    @Override
    public void setFloat(String path, float value) {
        this.set(path, TagDataType.FLOAT.createTag(value));
    }

    @Override
    public float getFloat(String path, float def) {
        Tag<?> tag = this.get(path);
        return tag != null && tag.getType() == TagDataType.FLOAT ? (Float)tag.getValue() : def;
    }

    @Override
    public void setDouble(String path, double value) {
        this.set(path, TagDataType.DOUBLE.createTag(value));
    }

    @Override
    public double getDouble(String path, double def) {
        Tag<?> tag = this.get(path);
        return tag != null && tag.getType() == TagDataType.DOUBLE ? (Double)tag.getValue() : def;
    }

    @Override
    public void setItemStack(String path, ItemStack value) {
        this.set(path, TagDataType.ITEM_STACK.toTag(value));
    }

    @NotNull
    @Override
    public ItemStack getItemStack(String path) {
        ItemStack stack = TagDataType.ITEM_STACK.fromTagOrNull(this.get(path));
        return stack == null ? new ItemStack(Material.AIR) : stack;
    }

    @Override
    public void setUUID(String path, UUID value) {
        this.set(path, TagDataType.UUID.toTag(value));
    }

    @Nullable
    @Override
    public UUID getUUID(String path) {
        return TagDataType.UUID.fromTagOrNull(this.get(path));
    }

    @Override
    public void setLocation(String path, @NotNull Location value) {
        this.setSerializable(path, Location.class, value);
    }

    @Nullable
    @Override
    public Location getLocation(String path) {
        return this.getSerializable(path, Location.class);
    }

    @NotNull
    @Override
    public Location getLocation(String path, @NotNull Location def) {
        Location loc = this.getSerializable(path, Location.class);
        return loc == null ? def : loc;
    }

    @Override
    public void setNamespacedKey(String path, @NotNull NamespacedKey value) {
        this.setString(path, value.toString());
    }

    @NotNull
    @Override
    public NamespacedKey getNamespacedKey(String path) {
        String stringified = this.getString(path, "");
        if (!stringified.isEmpty()) {
            String[] parts = stringified.split(":");
            return new NamespacedKey(parts[0], parts[1]);
        } else {
            ConsoleMessenger.log("Could not read namespaced key: '" + stringified + "'");
            return new NamespacedKey("", "");
        }
    }

    @Override
    public void setStorage(String path, DataStorage value) {
        if (value instanceof TagDataStorage tagStorage) {
            this.set(path, tagStorage.root);
        } else {
            ConsoleMessenger.bug("Cannot add data storage to tag storage, because it is of a different type!", this);
        }
    }

    @Nullable
    @Override
    public DataStorage getStorage(String path) {
        Tag<?> tag = this.get(path);
        if (tag == null) {
            return null;
        } else {
            return tag.getType() != TagDataType.COMPOUND ? null : new TagDataStorage((Tag.CompoundTag)tag);
        }
    }

    @Override
    public void erase(String path) {
        NodeLikeData.removeNested(this.root, path);
    }

    @Override
    public boolean contains(String path) {
        return NodeLikeData.containsFullPath(this.root, path);
    }

    @Override
    public void clear() {
        this.root = new Tag.CompoundTag(new TagTree());
    }

    public TagTree getTree() {
        return this.root.getValue();
    }

    public void setTree(TagTree tree) {
        this.root = new Tag.CompoundTag(tree);
    }

    @Nullable
    private Tag<?> get(String path) {
        return NodeLikeData.getNested(this.root, path);
    }

    private void set(String key, Tag<?> tag) {
        NodeLikeData.setNested(this.root, key, tag, () -> new Tag.CompoundTag(new TagTree()));
    }
}
