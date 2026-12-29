package io.github.steaf23.bingoreloaded.data.core.tag;

import io.github.steaf23.bingoreloaded.data.core.node.NodeLikeData;
import java.io.ByteArrayOutputStream;
import org.jetbrains.annotations.Nullable;

public interface Tag<T> extends NodeLikeData.Node {
    TagDataType<T> getType();

    T getValue();

    default void writePayloadBytes(ByteArrayOutputStream stream) {
        this.getType().writeBytes(this.getValue(), stream);
    }

    public static record ByteArrayTag(byte[] data) implements Tag<byte[]> {
        @Override
        public TagDataType<byte[]> getType() {
            return TagDataType.BYTE_ARRAY;
        }

        public byte[] getValue() {
            return this.data;
        }
    }

    public static record ByteTag(byte value) implements Tag<Byte> {
        @Override
        public TagDataType<Byte> getType() {
            return TagDataType.BYTE;
        }

        public Byte getValue() {
            return this.value;
        }
    }

    public static record CompoundTag(TagTree data) implements Tag<TagTree>, NodeLikeData.NodeBranch<Tag<?>> {
        @Override
        public TagDataType<TagTree> getType() {
            return TagDataType.COMPOUND;
        }

        public TagTree getValue() {
            return this.data;
        }

        @Nullable
        public Tag<?> getData(String path) {
            return this.data.getChild(path);
        }

        public void putData(String path, @Nullable Tag<?> newData) {
            this.data.putChild(path, newData);
        }

        @Override
        public void removeData(String path) {
            this.data.removeChild(path);
        }

        @Override
        public boolean contains(String path) {
            return this.data.containsChild(path);
        }

        @Override
        public boolean isEmpty() {
            return this.data.isEmpty();
        }
    }

    public static record DoubleTag(double value) implements Tag<Double> {
        @Override
        public TagDataType<Double> getType() {
            return TagDataType.DOUBLE;
        }

        public Double getValue() {
            return this.value;
        }
    }

    public static record FloatTag(float value) implements Tag<Float> {
        @Override
        public TagDataType<Float> getType() {
            return TagDataType.FLOAT;
        }

        public Float getValue() {
            return this.value;
        }
    }

    public static record IntegerArrayTag(int[] data) implements Tag<int[]> {
        @Override
        public TagDataType<int[]> getType() {
            return TagDataType.INT_ARRAY;
        }

        public int[] getValue() {
            return this.data;
        }
    }

    public static record IntegerTag(int value) implements Tag<Integer> {
        @Override
        public TagDataType<Integer> getType() {
            return TagDataType.INT;
        }

        public Integer getValue() {
            return this.value;
        }
    }

    public static record ListTag(TagList data) implements Tag<TagList> {
        @Override
        public TagDataType<TagList> getType() {
            return TagDataType.LIST;
        }

        public TagList getValue() {
            return this.data;
        }
    }

    public static record LongArrayTag(long[] data) implements Tag<long[]> {
        @Override
        public TagDataType<long[]> getType() {
            return TagDataType.LONG_ARRAY;
        }

        public long[] getValue() {
            return this.data;
        }
    }

    public static record LongTag(long value) implements Tag<Long> {
        @Override
        public TagDataType<Long> getType() {
            return TagDataType.LONG;
        }

        public Long getValue() {
            return this.value;
        }
    }

    public static record ShortTag(short value) implements Tag<Short> {
        @Override
        public TagDataType<Short> getType() {
            return TagDataType.SHORT;
        }

        public Short getValue() {
            return this.value;
        }
    }

    public static record StringTag(String value) implements Tag<String> {
        @Override
        public TagDataType<String> getType() {
            return TagDataType.STRING;
        }

        public String getValue() {
            return this.value;
        }
    }
}
