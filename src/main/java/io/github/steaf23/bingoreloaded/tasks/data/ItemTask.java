package io.github.steaf23.bingoreloaded.tasks.data;

import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import io.github.steaf23.playerdisplay.util.ComponentUtils;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

public record ItemTask(Material material, int count) implements TaskData {
    public ItemTask(Material material) {
        this(material, 1);
    }

    public ItemTask(Material material, int count) {
        this.material = material;
        this.count = Math.min(64, Math.max(1, count));
    }

    @Override
    public Component getName() {
        return Component.text().color(NamedTextColor.YELLOW).append(Component.text(this.count + "x ")).append(ComponentUtils.itemName(this.material)).build();
    }

    @Override
    public Component[] getItemDescription() {
        return BingoMessage.LORE_ITEM.asMultiline(NamedTextColor.DARK_AQUA, Component.text(this.count));
    }

    @Override
    public Component getChatDescription() {
        return Component.text().append(this.getItemDescription()).build();
    }

    @NotNull
    @Override
    public PersistentDataContainer pdcSerialize(PersistentDataContainer stream) {
        stream.set(GameTask.getTaskDataKey("item"), PersistentDataType.STRING, this.material.name());
        stream.set(GameTask.getTaskDataKey("count"), PersistentDataType.INTEGER, this.count);
        return stream;
    }

    @Override
    public int getRequiredAmount() {
        return this.count;
    }

    public static ItemTask fromPdc(PersistentDataContainer pdc) {
        Material item = Material.valueOf(pdc.getOrDefault(GameTask.getTaskDataKey("item"), PersistentDataType.STRING, "BEDROCK"));
        int count = pdc.getOrDefault(GameTask.getTaskDataKey("count"), PersistentDataType.INTEGER, Integer.valueOf(1));
        return new ItemTask(item, count);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        } else if (o != null && this.getClass() == o.getClass()) {
            ItemTask itemTask = (ItemTask)o;
            return this.material == itemTask.material;
        } else {
            return false;
        }
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.material);
    }

    @Override
    public boolean isTaskEqual(TaskData other) {
        return other instanceof ItemTask itemTask ? this.material.equals(itemTask.material) : false;
    }
}
