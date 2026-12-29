package io.github.steaf23.bingoreloaded.data;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.data.core.DataAccessor;
import io.github.steaf23.bingoreloaded.data.core.DataStorage;
import io.github.steaf23.bingoreloaded.tasks.data.AdvancementTask;
import io.github.steaf23.bingoreloaded.tasks.data.ItemTask;
import io.github.steaf23.bingoreloaded.tasks.data.StatisticTask;
import io.github.steaf23.bingoreloaded.tasks.data.TaskData;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.Material;

public class TaskListData {
    public static final Set<String> DEFAULT_LIST_NAMES = Set.of(
        "default_items", "default_advancements", "default_statistics", "default_items_hardcore", "default_advancements_hardcore", "default_statistics_hardcore"
    );
    private final DataAccessor data = BingoReloaded.getDataAccessor("data/" + BingoReloaded.getDefaultTasksVersion());
    private static final Set<Material> BLACKLISTED_MATERIALS = Set.of(
        Material.CLAY, Material.LEATHER_HELMET, Material.LEATHER_CHESTPLATE, Material.LEATHER_LEGGINGS, Material.LEATHER_BOOTS, Material.POTATO
    );
    private static final Set<Material> FILTERED_ITEMS = Set.of(
        Material.CLAY, Material.LEATHER_HELMET, Material.LEATHER_CHESTPLATE, Material.LEATHER_LEGGINGS, Material.LEATHER_BOOTS, Material.POTATO
    );

    public Set<TaskData> getTasks(String listName, boolean withStatistics, boolean withAdvancements) {
        return (Set<TaskData>)(!this.data.contains(listName + ".tasks")
            ? new HashSet<>()
            : this.data
                .getSerializableList(listName + ".tasks", TaskData.class)
                .stream()
                .filter(
                    i -> i != null
                            && (!(i instanceof StatisticTask) || withStatistics)
                            && (!(i instanceof AdvancementTask) || withAdvancements)
                            && (!(i instanceof ItemTask task) || !FILTERED_ITEMS.contains(task.material()))
                )
                .collect(Collectors.toSet()));
    }

    public int getTaskCount(String listName) {
        return this.data.getInt(listName + ".size", 0);
    }

    public void saveTasksFromGroup(String listName, List<TaskData> group, List<TaskData> tasksToSave) {
        Set<TaskData> savedTasks = this.getTasks(listName, true, true);

        for (TaskData t : group.stream().filter(existing -> tasksToSave.stream().noneMatch(i -> i.equals(existing))).collect(Collectors.toSet())) {
            savedTasks.remove(t);
        }

        for (TaskData task : tasksToSave) {
            if (!savedTasks.add(task)) {
                savedTasks.remove(task);
                savedTasks.add(task);
            }
        }

        this.data.setSerializableList(listName + ".tasks", TaskData.class, new ArrayList<>(savedTasks));
        this.data.setInt(listName + ".size", savedTasks.size());
        this.data.saveChanges();
    }

    public boolean removeList(String listName) {
        if (!this.data.contains(listName)) {
            return false;
        } else if (DEFAULT_LIST_NAMES.contains(listName)) {
            ConsoleMessenger.error("Cannot remove default lists!");
            return false;
        } else {
            this.data.erase(listName);
            this.data.saveChanges();
            return true;
        }
    }

    public boolean duplicateList(String listName) {
        if (!this.data.contains(listName)) {
            return false;
        } else {
            DataStorage list = this.data.getStorage(listName);
            String newName = listName + "_copy";
            if (this.data.contains(newName)) {
                return false;
            } else {
                this.data.setStorage(newName, list);
                this.data.saveChanges();
                return true;
            }
        }
    }

    public boolean renameList(String oldName, String newName) {
        if (DEFAULT_LIST_NAMES.contains(oldName) || DEFAULT_LIST_NAMES.contains(newName)) {
            return false;
        } else if (!this.data.contains(oldName)) {
            return false;
        } else if (this.data.contains(newName)) {
            return false;
        } else {
            DataStorage list = this.data.getStorage(oldName);
            this.data.setStorage(newName, list);
            this.data.erase(oldName);
            this.data.saveChanges();
            return true;
        }
    }

    public Set<String> getListNames() {
        return this.data.getKeys();
    }
}
