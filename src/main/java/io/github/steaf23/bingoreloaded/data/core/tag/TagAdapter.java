package io.github.steaf23.bingoreloaded.data.core.tag;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public interface TagAdapter<T, Base> {
    TagDataType<Base> getBaseType();

    @NotNull
    T fromTag(Tag<Base> var1);

    @NotNull
    Tag<Base> toTag(T var1);

    default T fromTagOrNull(@Nullable Tag<?> tag) {
        if (tag == null) {
            return null;
        } else {
            return tag.getType() == this.getBaseType() ? this.fromTag((Tag<Base>)tag) : null;
        }
    }
}
