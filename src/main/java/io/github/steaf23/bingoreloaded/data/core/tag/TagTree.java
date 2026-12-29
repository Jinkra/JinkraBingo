package io.github.steaf23.bingoreloaded.data.core.tag;

import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class TagTree {
    private final Map<String, Tag<?>> tags = new HashMap<>();

    public Set<String> getKeys() {
        return this.tags.keySet();
    }

    public Tag<?> getChild(String path) {
        return this.tags.get(path);
    }

    public void putChild(String path, Tag<?> data) {
        if (data == null) {
            this.tags.remove(path);
        } else {
            this.tags.put(path, data);
        }
    }

    public void removeChild(String path) {
        this.tags.remove(path);
    }

    public boolean containsChild(String path) {
        return this.tags.containsKey(path);
    }

    public boolean isEmpty() {
        return this.tags.isEmpty();
    }

    public void getPayload(ByteArrayOutputStream stream) {
        for (String name : this.getKeys()) {
            Tag<?> tag = this.tags.get(name);
            stream.write(tag.getType().getId());
            ByteHelper.writeString(name, stream);
            tag.writePayloadBytes(stream);
        }

        stream.write(0);
    }

    public static TagTree fromPayload(ByteArrayInputStream stream) {
        TagTree tree = new TagTree();

        for (byte id = (byte)stream.read(); id != 0; id = (byte)stream.read()) {
            String name = ByteHelper.readString(stream);
            TagDataType<?> type = TagDataType.getTypeFromId(id);
            if (type == null) {
                ConsoleMessenger.error("Error while decoding NBT input stream");
                return null;
            }

            tree.putChild(name, type.createTagFromStream(stream));
        }

        return tree;
    }
}
