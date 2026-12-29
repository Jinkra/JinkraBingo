package io.github.steaf23.bingoreloaded.tasks.data;

import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import io.github.steaf23.playerdisplay.util.ComponentUtils;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent.Builder;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.advancement.Advancement;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

public record AdvancementTask(Advancement advancement) implements TaskData {
    @Override
    public Component getName() {
        Builder builder = Component.text().append(Component.text("[")).color(NamedTextColor.GREEN).decorate(TextDecoration.ITALIC);
        if (this.advancement == null) {
            ConsoleMessenger.log("Could not get advancement, returning null!");
            builder.append(Component.text("no advancement?"));
        } else {
            builder.append(ComponentUtils.advancementTitle(this.advancement));
        }

        builder.append(Component.text("]"));
        return builder.build();
    }

    @Override
    public Component[] getItemDescription() {
        return BingoMessage.LORE_ADVANCEMENT.asMultiline(NamedTextColor.DARK_AQUA);
    }

    @Override
    public Component getChatDescription() {
        return ComponentUtils.advancementDescription(this.advancement).color(NamedTextColor.DARK_AQUA);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        } else if (o != null && this.getClass() == o.getClass()) {
            AdvancementTask that = (AdvancementTask)o;
            return this.advancement == null ? that.advancement == null : this.advancement.getKey().equals(that.advancement.getKey());
        } else {
            return false;
        }
    }

    @Override
    public int hashCode() {
        return this.advancement.getKey().hashCode();
    }

    @Override
    public boolean isTaskEqual(TaskData other) {
        return this.equals(other);
    }

    @NotNull
    @Override
    public PersistentDataContainer pdcSerialize(PersistentDataContainer stream) {
        stream.set(GameTask.getTaskDataKey("advancement"), PersistentDataType.STRING, this.advancement.getKey().toString());
        return stream;
    }

    @Override
    public int getRequiredAmount() {
        return 1;
    }

    public static AdvancementTask fromPdc(PersistentDataContainer pdc) {
        Advancement a = Bukkit.getAdvancement(
            NamespacedKey.fromString(pdc.getOrDefault(GameTask.getTaskDataKey("advancement"), PersistentDataType.STRING, "minecraft:story/mine_stone"))
        );
        return new AdvancementTask(a);
    }
}
