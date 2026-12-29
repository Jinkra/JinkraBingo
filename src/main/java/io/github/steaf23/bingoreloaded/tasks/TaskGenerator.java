package io.github.steaf23.bingoreloaded.tasks;

import io.github.steaf23.bingoreloaded.cards.CardSize;
import io.github.steaf23.bingoreloaded.data.BingoCardData;
import io.github.steaf23.bingoreloaded.data.TaskListData;
import io.github.steaf23.bingoreloaded.tasks.data.ItemTask;
import io.github.steaf23.bingoreloaded.tasks.data.TaskData;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.bukkit.Material;

public class TaskGenerator {
    private static final TaskData DEFAULT_TASK = new ItemTask(Material.DIRT, 1);

    public static List<GameTask> generateCardTasks(TaskGenerator.GeneratorSettings settings) {
        BingoCardData cardsData = new BingoCardData();
        TaskListData listsData = cardsData.lists();
        Random shuffler;
        if (settings.seed == 0) {
            shuffler = new Random();
        } else {
            shuffler = new Random((long)settings.seed);
        }

        Map<String, List<TaskData>> taskMap = new HashMap<>();

        for (String listName : cardsData.getListNames(settings.cardName)) {
            List<TaskData> tasks = new ArrayList<>(listsData.getTasks(listName, settings.includeStatistics, settings.includeAdvancements));
            if (!tasks.isEmpty()) {
                // 读出来的顺序每次启动都可能不同，先排好，同一个种子才会出同一张卡
                tasks.sort(java.util.Comparator.comparing(Object::toString));
                Collections.shuffle(tasks, shuffler);
                taskMap.put(listName, tasks);
            }
        }

        List<String> ticketList = new ArrayList<>();

        for (String listNamex : cardsData.getListsSortedByMin(settings.cardName)) {
            if (taskMap.containsKey(listNamex)) {
                int proportionalMin = Math.max(1, cardsData.getListMin(settings.cardName, listNamex));

                for (int i = 0; i < proportionalMin; i++) {
                    ticketList.add(listNamex);
                }
            }
        }

        List<String> overflowList = new ArrayList<>();

        for (String listNamexx : cardsData.getListNames(settings.cardName)) {
            int listMin = cardsData.getListMin(settings.cardName, listNamexx);
            int listMax = cardsData.getListMax(settings.cardName, listNamexx);
            if (taskMap.containsKey(listNamexx)) {
                int proportionalMin = Math.max(1, listMin);
                int proportionalMax = listMax;

                for (int i = 0; i < proportionalMax - proportionalMin; i++) {
                    overflowList.add(listNamexx);
                }
            }
        }

        int fullCardSize = settings.size.fullCardSize;
        Collections.shuffle(overflowList, shuffler);
        ticketList.addAll(overflowList);
        if (ticketList.size() > fullCardSize) {
            ticketList = ticketList.subList(0, fullCardSize);
        }

        List<TaskData> newTasks = new ArrayList<>();

        for (String listNamexxx : ticketList) {
            List<TaskData> tasks = taskMap.get(listNamexxx);
            if (!tasks.isEmpty()) {
                newTasks.add(tasks.removeLast());
            } else {
                ConsoleMessenger.error("Found empty task list '" + listNamexxx + "'.");
            }
        }

        while (newTasks.size() < fullCardSize) {
            newTasks.add(DEFAULT_TASK);
        }

        newTasks = newTasks.subList(0, fullCardSize);
        Collections.shuffle(newTasks, shuffler);
        return newTasks.stream().map(t -> new GameTask(t, settings.displayMode())).toList();
    }

    public static record GeneratorSettings(
        String cardName, int seed, boolean includeAdvancements, boolean includeStatistics, CardSize size, GameTask.TaskDisplayMode displayMode
    ) {
    }
}
