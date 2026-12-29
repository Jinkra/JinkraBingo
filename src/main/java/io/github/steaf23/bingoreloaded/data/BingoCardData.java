package io.github.steaf23.bingoreloaded.data;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.data.core.DataAccessor;
import io.github.steaf23.bingoreloaded.data.core.DataStorage;
import io.github.steaf23.bingoreloaded.tasks.data.ItemTask;
import io.github.steaf23.bingoreloaded.tasks.data.TaskData;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

public class BingoCardData {
    public static final Set<String> DEFAULT_CARD_NAMES = Set.of("default_card", "default_card_hardcore");
    private final TaskListData listsData = new TaskListData();
    public static final byte MAX_ITEMS = 36;
    public static final byte MIN_ITEMS = 1;
    private final DataAccessor data = BingoReloaded.getDataAccessor("data/cards");

    public boolean removeCard(String cardName) {
        if (!this.data.contains(cardName)) {
            return false;
        } else if (DEFAULT_CARD_NAMES.contains(cardName)) {
            ConsoleMessenger.error("Cannot remove default card!");
            return false;
        } else {
            this.data.erase(cardName);
            this.data.saveChanges();
            return true;
        }
    }

    public boolean duplicateCard(String cardName) {
        if (!this.data.contains(cardName)) {
            return false;
        } else {
            DataStorage card = this.data.getStorage(cardName);
            this.data.setStorage(cardName + "_copy", card);
            this.data.saveChanges();
            return true;
        }
    }

    public boolean renameCard(String cardName, String newName) {
        if (DEFAULT_CARD_NAMES.contains(cardName) || DEFAULT_CARD_NAMES.contains(newName)) {
            return false;
        } else if (!this.data.contains(cardName)) {
            return false;
        } else if (this.data.contains(newName)) {
            return false;
        } else {
            DataStorage card = this.data.getStorage(cardName);
            this.data.setStorage(newName, card);
            this.data.erase(cardName);
            this.data.saveChanges();
            return true;
        }
    }

    public Set<String> getCardNames() {
        return this.data.getKeys();
    }

    public byte getListMax(String cardName, String listName) {
        return this.data.getByte(cardName + "." + listName + ".max", (byte)36);
    }

    public byte getListMin(String cardName, String listName) {
        return this.data.getByte(cardName + "." + listName + ".min", (byte)1);
    }

    public void setList(String cardName, String listName, int max, int min) {
        this.data.setByte(cardName + "." + listName + ".max", (byte)Math.min(max, 36));
        this.data.setByte(cardName + "." + listName + ".min", (byte)Math.max(min, 1));
        this.data.saveChanges();
    }

    public void removeList(String cardName, String listName) {
        this.data.erase(cardName + "." + listName);
    }

    public ItemTask getRandomItemTask(String cardName) {
        return this.getRandomItemTask(cardName, new Random());
    }

    public ItemTask getRandomItemTask(String cardName, @NotNull Random generator) {
        List<TaskData> tasks = new ArrayList<>();
        this.getListNames(cardName).forEach(l -> tasks.addAll(this.listsData.getTasks(l, false, false)));
        List<TaskData> allItemTasks = tasks.stream().filter(task -> task instanceof ItemTask).toList();
        return !allItemTasks.isEmpty() ? (ItemTask)allItemTasks.get(Math.abs(generator.nextInt(allItemTasks.size()))) : new ItemTask(Material.DIRT, 1);
    }

    public TaskData getRandomTask(String cardName, @NotNull Random generator, boolean withStatistics, boolean withAdvancements) {
        List<TaskData> allTasks = this.getAllTasks(cardName, withStatistics, withAdvancements);
        return (TaskData)(!allTasks.isEmpty() ? allTasks.get(Math.abs(generator.nextInt(allTasks.size()))) : new ItemTask(Material.DIRT, 1));
    }

    public List<TaskData> getAllTasks(String cardName, boolean withStatistics, boolean withAdvancements) {
        List<TaskData> tasks = new ArrayList<>();
        this.getListNames(cardName).forEach(l -> tasks.addAll(this.listsData.getTasks(l, withStatistics, withAdvancements)));
        return tasks;
    }

    public Set<String> getListNames(String cardName) {
        return (Set<String>)(!this.data.contains(cardName) ? new HashSet<>() : this.data.getStorage(cardName).getKeys());
    }

    public List<String> getListsSortedByMin(String cardName) {
        List<String> result = new ArrayList<>(this.data.getStorage(cardName).getKeys());
        result.sort((a, b) -> Integer.compare(this.getListMin(cardName, a), this.getListMin(cardName, b)));
        return result;
    }

    public List<String> getListsSortedByMax(String cardName) {
        List<String> result = new ArrayList<>(this.data.getStorage(cardName).getKeys());
        result.sort((a, b) -> Integer.compare(this.getListMax(cardName, a), this.getListMax(cardName, b)));
        return result;
    }

    public TaskListData lists() {
        return this.listsData;
    }
}
