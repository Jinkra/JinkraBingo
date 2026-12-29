package io.github.steaf23.bingoreloaded.tasks.data;

import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.tasks.BingoStatistic;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import io.github.steaf23.playerdisplay.util.ComponentUtils;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent.Builder;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.Statistic;
import org.bukkit.entity.EntityType;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

public record StatisticTask(BingoStatistic statistic, int count) implements TaskData {
    public StatisticTask(BingoStatistic statistic) {
        this(statistic, 1);
    }

    public StatisticTask(BingoStatistic statistic, int count) {
        this.statistic = statistic;
        this.count = Math.min(64, Math.max(1, count));
    }

    @Override
    public Component getName() {
        Component amount = Component.text(this.count);
        Builder builder = Component.text().append(Component.text("*")).color(NamedTextColor.LIGHT_PURPLE).decorate(TextDecoration.ITALIC);
        switch (this.statistic.getCategory()) {
            case ROOT_STATISTIC:
                if (this.statistic.stat() == Statistic.KILL_ENTITY) {
                    Component entityName = ComponentUtils.entityName(this.statistic.entityType());
                    Component[] inPlaceArguments = new Component[]{amount, Component.empty()};
                    builder.append(ComponentUtils.statistic(this.statistic.stat(), inPlaceArguments))
                        .append(Component.text(" ("))
                        .append(entityName)
                        .append(Component.text(")"));
                } else if (this.statistic.stat() == Statistic.ENTITY_KILLED_BY) {
                    Component entityName = ComponentUtils.entityName(this.statistic.entityType());
                    Component[] inPlaceArguments = new Component[]{Component.empty(), amount, Component.empty()};
                    builder.append(Component.text(" ("))
                        .append(entityName)
                        .append(Component.text(")"))
                        .append(ComponentUtils.statistic(this.statistic.stat(), inPlaceArguments));
                } else {
                    builder.append(ComponentUtils.statistic(this.statistic.stat()))
                        .append(Component.text(" "))
                        .append(ComponentUtils.itemName(this.statistic.materialType()))
                        .append(Component.text(": "))
                        .append(amount);
                }
                break;
            case TRAVEL:
                builder.append(ComponentUtils.statistic(this.statistic.stat()))
                    .append(Component.text(": "))
                    .append(Component.text(this.count * 10))
                    .append(Component.text(" Blocks"));
                break;
            default:
                builder.append(ComponentUtils.statistic(this.statistic.stat())).append(Component.text(": ")).append(amount);
        }

        builder.append(Component.text("*"));
        return builder.build();
    }

    @Override
    public Component[] getItemDescription() {
        return BingoMessage.LORE_STATISTIC.asMultiline(NamedTextColor.DARK_AQUA);
    }

    @Override
    public Component getChatDescription() {
        return Component.text().append(this.getItemDescription()).build();
    }

    @Override
    public boolean isTaskEqual(TaskData other) {
        return other instanceof StatisticTask statisticTask ? this.statistic.equals(statisticTask.statistic) : false;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        } else if (o != null && this.getClass() == o.getClass()) {
            StatisticTask that = (StatisticTask)o;
            return Objects.equals(this.statistic, that.statistic);
        } else {
            return false;
        }
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.statistic);
    }

    @NotNull
    @Override
    public PersistentDataContainer pdcSerialize(PersistentDataContainer stream) {
        stream.set(GameTask.getTaskDataKey("statistic"), PersistentDataType.STRING, this.statistic.stat().name());
        if (this.statistic.materialType() != null) {
            stream.set(GameTask.getTaskDataKey("item"), PersistentDataType.STRING, this.statistic.materialType().name());
        }

        if (this.statistic.entityType() != null) {
            stream.set(GameTask.getTaskDataKey("entity"), PersistentDataType.STRING, this.statistic.entityType().name());
        }

        stream.set(GameTask.getTaskDataKey("count"), PersistentDataType.INTEGER, this.count);
        return stream;
    }

    @Override
    public int getRequiredAmount() {
        return this.count;
    }

    public static StatisticTask fromPdc(PersistentDataContainer pdc) {
        Statistic stat = Statistic.valueOf(pdc.getOrDefault(GameTask.getTaskDataKey("statistic"), PersistentDataType.STRING, "stat.minecraft.bell_ring"));
        Material item = null;
        if (pdc.has(GameTask.getTaskDataKey("item"), PersistentDataType.STRING)) {
            item = Material.valueOf(pdc.get(GameTask.getTaskDataKey("item"), PersistentDataType.STRING));
        }

        EntityType entity = null;
        if (pdc.has(GameTask.getTaskDataKey("entity"), PersistentDataType.STRING)) {
            entity = EntityType.valueOf(pdc.get(GameTask.getTaskDataKey("entity"), PersistentDataType.STRING));
        }

        int count = pdc.getOrDefault(GameTask.getTaskDataKey("count"), PersistentDataType.INTEGER, Integer.valueOf(1));
        return new StatisticTask(new BingoStatistic(stat, entity, item), count);
    }
}
