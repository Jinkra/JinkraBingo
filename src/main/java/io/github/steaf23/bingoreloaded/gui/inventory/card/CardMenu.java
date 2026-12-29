package io.github.steaf23.bingoreloaded.gui.inventory.card;

import io.github.steaf23.bingoreloaded.tasks.GameTask;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.HumanEntity;

public interface CardMenu {
    void setInfo(Component var1, Component... var2);

    void updateTasks(List<GameTask> var1);

    void open(HumanEntity var1);

    CardMenu copy();
}
