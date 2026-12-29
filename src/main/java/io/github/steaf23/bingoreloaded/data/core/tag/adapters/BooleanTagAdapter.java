package io.github.steaf23.bingoreloaded.data.core.tag.adapters;

import io.github.steaf23.bingoreloaded.data.core.tag.Tag;
import io.github.steaf23.bingoreloaded.data.core.tag.TagAdapter;
import io.github.steaf23.bingoreloaded.data.core.tag.TagDataType;
import org.jetbrains.annotations.NotNull;

public class BooleanTagAdapter implements TagAdapter<Boolean, Byte> {
    @Override
    public TagDataType<Byte> getBaseType() {
        return TagDataType.BYTE;
    }

    @NotNull
    public Boolean fromTag(Tag<Byte> node) {
        return node.getValue() == 1;
    }

    @NotNull
    public Tag<Byte> toTag(Boolean value) {
        return new Tag.ByteTag(value ? (byte)1 : (byte)0);
    }
}
