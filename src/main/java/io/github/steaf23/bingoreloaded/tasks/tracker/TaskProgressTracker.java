package io.github.steaf23.bingoreloaded.tasks.tracker;

import org.bukkit.GameMode;
import io.github.steaf23.bingoreloaded.slatt.SlattItemWatcher;
import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.cards.TaskCard;
import io.github.steaf23.bingoreloaded.data.config.BingoOptions;
import io.github.steaf23.bingoreloaded.event.BingoDeathmatchTaskCompletedEvent;
import io.github.steaf23.bingoreloaded.event.BingoStatisticCompletedEvent;
import io.github.steaf23.bingoreloaded.event.BingoTaskProgressCompletedEvent;
import io.github.steaf23.bingoreloaded.gameloop.phase.BingoGame;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.tasks.BingoStatistic;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import io.github.steaf23.bingoreloaded.tasks.data.AdvancementTask;
import io.github.steaf23.bingoreloaded.tasks.data.ItemTask;
import io.github.steaf23.bingoreloaded.tasks.data.StatisticTask;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import io.github.steaf23.playerdisplay.util.DebugLogger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Registry;
import org.bukkit.advancement.AdvancementProgress;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerAdvancementDoneEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerStatisticIncrementEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

public class TaskProgressTracker {
    private final BingoGame game;
    private final Map<GameTask, List<TaskProgressTracker.TaskProgress>> progressMap;
    private final StatisticTracker statisticTracker;

    public TaskProgressTracker(BingoGame game) {
        this.game = game;
        this.progressMap = new HashMap<>();
        this.statisticTracker = new StatisticTracker();
        if (!game.getConfig().getOptionValue(BingoOptions.DISABLE_ADVANCEMENTS)) {
            ConsoleMessenger.log("Revoking all advancements from participants...");
            DebugLogger.addLog("Revoking all advancements");
            List<Player> allPlayers = new ArrayList<>();

            for (BingoParticipant participant : game.getTeamManager().getParticipants()) {
                participant.sessionPlayer().ifPresent(allPlayers::add);
            }

            Registry.ADVANCEMENT.stream().forEach(advancement -> {
                for (Player p : allPlayers) {
                    AdvancementProgress progress = p.getAdvancementProgress(advancement);

                    for (String criteria : advancement.getCriteria()) {
                        progress.revokeCriteria(criteria);
                    }
                }
            });
        }
    }

    public void startTrackingTask(GameTask task) {
        this.progressMap.put(task, new ArrayList<>());

        for (BingoParticipant participant : this.game.getTeamManager().getParticipants()) {
            Optional<TaskCard> card = participant.getTeam().getCard();
            if (!card.isEmpty() && card.get().getTasks().contains(task)) {
                int finalCount = task.data.getRequiredAmount();
                if (task.type == GameTask.TaskType.ADVANCEMENT) {
                    AdvancementTask advancementTask = (AdvancementTask)task.data;
                    participant.sessionPlayer().ifPresent(player -> {
                        AdvancementProgress progress = player.getAdvancementProgress(advancementTask.advancement());
                        progress.getAwardedCriteria().forEach(progress::revokeCriteria);
                        DebugLogger.addLog("Revoking advancement " + advancementTask.advancement().getKey().getKey() + " for player " + player.getName());
                    });
                } else if (task.type == GameTask.TaskType.STATISTIC) {
                    StatisticTask statisticTask = (StatisticTask)task.data;
                    this.statisticTracker.addStatistic(statisticTask, participant);
                }

                this.progressMap.get(task).add(new TaskProgressTracker.TaskProgress(participant, finalCount));
            }
        }
    }

    public void handlePlayerAdvancementDone(PlayerAdvancementDoneEvent event) {
        BingoParticipant participant = this.getValidParticipant(event.getPlayer());
        if (participant != null) {
            if (this.game.getDeathMatchTask() == null) {
                if (!event.getAdvancement().getKey().getKey().startsWith("recipes")) {
                    DebugLogger.addLog("Advancement " + event.getAdvancement().getKey().getKey() + " completed by " + event.getPlayer().getName());
                }

                this.updateProgressFromEvent(participant, (task, progress) -> {
                    if (task.type != GameTask.TaskType.ADVANCEMENT) {
                        return false;
                    } else {
                        AdvancementTask data = (AdvancementTask)task.data;
                        if (!data.advancement().getKey().equals(event.getAdvancement().getKey())) {
                            return false;
                        } else {
                            progress.addProgress(1);
                            DebugLogger.addLog("Completed task " + event.getAdvancement().getKey().getKey() + " completed by player " + participant.getName());
                            return this.tryCompleteTask(task, progress);
                        }
                    }
                });
            }
        }
    }

    public void handleBingoStatisticCompleted(BingoStatisticCompletedEvent event) {
        BingoParticipant participant = this.getValidParticipant(event.getParticipant());
        if (participant != null) {
            if (this.game.getDeathMatchTask() == null) {
                this.updateProgressFromEvent(participant, (task, progress) -> {
                    if (task.type != GameTask.TaskType.STATISTIC) {
                        return false;
                    } else {
                        BingoStatistic statistic = event.getStatistic();
                        StatisticTask data = (StatisticTask)task.data;
                        if (!data.statistic().equals(statistic)) {
                            return false;
                        } else {
                            progress.setProgress(data.getRequiredAmount());
                            return this.tryCompleteTask(task, progress);
                        }
                    }
                });
            }
        }
    }

    public void handlePlayerStatIncrement(PlayerStatisticIncrementEvent event) {
        this.statisticTracker.handleStatisticIncrement(event, this.game);
    }

    /** 检查玩家身上所有物品能否完成任务，桶装水、岩浆这类不经过背包点击的物品也算。 */
    public void scanCarriedItems(BingoParticipant participant) {
        Player player = participant.sessionPlayer().orElse(null);
        if (this.getValidParticipant(player) == null || player.isDead() || player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }

        Set<Material> wanted = new HashSet<>();
        if (this.game.getDeathMatchTask() != null) {
            wanted.add(this.game.getDeathMatchTask().material);
        } else {
            for (GameTask task : this.progressMap.keySet()) {
                if (task.type == GameTask.TaskType.ITEM) {
                    wanted.add(((ItemTask)task.data).material());
                }
            }
        }

        for (ItemStack stack : SlattItemWatcher.carriedItems(player)) {
            if (this.game.hasEnded()) {
                return;
            }

            if (wanted.contains(stack.getType())) {
                this.completeItemSlot(stack, participant);
            }
        }
    }

    private ItemStack completeItemSlot(ItemStack item, BingoParticipant participant) {
        if (this.game.hasEnded() || item == null || SlattItemWatcher.isKitItem(item)) {
            return item;
        }

        if (participant != null && participant.getTeam() != null) {
            if (participant.getTeam().outOfTheGame) {
                return item;
            } else {
                GameTask deathMatchTask = this.game.getDeathMatchTask();
                if (deathMatchTask != null) {
                    if (item.getType().equals(deathMatchTask.material) && deathMatchTask.complete(participant, this.game.getGameTime())) {
                        BingoDeathmatchTaskCompletedEvent slotEvent = new BingoDeathmatchTaskCompletedEvent(participant.getSession(), deathMatchTask);
                        Bukkit.getPluginManager().callEvent(slotEvent);
                    }

                    return item;
                } else {
                    Set<GameTask> tasksToRemove = new HashSet<>();

                    for (GameTask task : this.progressMap.keySet()) {
                        for (TaskProgressTracker.TaskProgress progress : this.progressMap.get(task)) {
                            if (progress.participant.equals(participant) && task.type == GameTask.TaskType.ITEM) {
                                ItemTask data = (ItemTask)task.data;
                                if (data.material().equals(item.getType()) && data.count() <= item.getAmount()) {
                                    progress.setProgress(item.getAmount());
                                    if (this.tryCompleteTask(task, progress)) {
                                        if (participant.sessionPlayer().isPresent()) {
                                            if (this.game.getConfig().getOptionValue(BingoOptions.REMOVE_TASK_ITEMS)) {
                                                item.setAmount(item.getAmount() - data.getRequiredAmount());
                                            }

                                            participant.sessionPlayer().get().updateInventory();
                                        }

                                        tasksToRemove.add(task);
                                    }
                                }
                            }
                        }
                    }

                    tasksToRemove.forEach(this.progressMap::remove);
                    this.updateProgressFromEvent(participant, (taskx, progressx) -> {
                        if (taskx.type != GameTask.TaskType.ITEM) {
                            return false;
                        } else {
                            ItemTask datax = (ItemTask)taskx.data;
                            if (datax.material().equals(item.getType()) && datax.count() <= item.getAmount()) {
                                progressx.setProgress(item.getAmount());
                                if (!this.tryCompleteTask(taskx, progressx)) {
                                    return false;
                                } else {
                                    participant.sessionPlayer().ifPresent(player -> {
                                        if (this.game.getConfig().getOptionValue(BingoOptions.REMOVE_TASK_ITEMS)) {
                                            item.setAmount(item.getAmount() - datax.getRequiredAmount());
                                        }
                                    });
                                    return true;
                                }
                            } else {
                                return false;
                            }
                        }
                    });
                    return item;
                }
            }
        } else {
            return item;
        }
    }

    public void handleInventoryClicked(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player) {
            BingoParticipant participant = this.getValidParticipant(player);
            if (participant != null) {
                BingoReloaded.scheduleTask(task -> this.scanCarriedItems(participant));
            }
        }
    }

    public void handlePlayerPickupItem(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player) {
            BingoParticipant participant = this.getValidParticipant(player);
            if (participant != null) {
                ItemStack stack = event.getItem().getItemStack();
                int amount = stack.getAmount();
                stack = this.completeItemSlot(stack, participant);
                if (amount != stack.getAmount()) {
                    event.setCancelled(true);
                    ItemStack resultStack = stack.clone();
                    event.getItem().setItemStack(stack);
                    if (resultStack.getType() == Material.AIR || resultStack.getAmount() <= 0) {
                        return;
                    }

                    BingoReloaded.scheduleTask(task -> {
                        participant.sessionPlayer().ifPresent(p -> p.getWorld().dropItem(event.getItem().getLocation(), resultStack));
                        event.getItem().remove();
                    });
                }
            }
        }
    }

    public void handlePlayerDroppedItem(PlayerDropItemEvent event) {
        BingoParticipant participant = this.getValidParticipant(event.getPlayer());
        if (participant != null) {
            BingoReloaded.scheduleTask(task -> {
                ItemStack stack = event.getItemDrop().getItemStack();
                stack = this.completeItemSlot(stack, participant);
            });
        }
    }

    public void updateStatisticProgress() {
        this.statisticTracker.updateProgress();
    }

    public void removeTask(GameTask task) {
        this.progressMap.remove(task);
        if (task.type == GameTask.TaskType.STATISTIC) {
            this.statisticTracker.removeStatistic((StatisticTask)task.data);
        }
    }

    private boolean tryCompleteTask(GameTask task, TaskProgressTracker.TaskProgress progress) {
        if (!progress.isDone()) {
            return false;
        } else {
            BingoParticipant player = progress.participant;
            if (!(player.getSession().getPhase() instanceof BingoGame)) {
                return false;
            }

            return this.markComplete(task, player);
        }
    }

    /** 裁判直接判完成，不看物品。 */
    public void completeTask(GameTask task, BingoParticipant participant) {
        if (this.markComplete(task, participant)) {
            this.removeTask(task);
        }
    }

    private boolean markComplete(GameTask task, BingoParticipant player) {
        if (!task.complete(player, this.game.getGameTime())) {
            return false;
        }

        if (player.getTeam() == null) {
            ConsoleMessenger.bug("Player " + player.getName() + " is not in a valid team!", this);
            return true;
        }

        player.getTeam().getCard().ifPresent(card -> card.handleTaskCompleted(player, task, this.game.getGameTime()));
        BingoTaskProgressCompletedEvent progressCompletedEvent = new BingoTaskProgressCompletedEvent(player.getSession(), task);
        Bukkit.getPluginManager().callEvent(progressCompletedEvent);
        return true;
    }

    @Nullable
    private BingoParticipant getValidParticipant(@Nullable BingoParticipant participant) {
        return this.getValidParticipant(participant != null ? participant.sessionPlayer().orElse(null) : null);
    }

    @Nullable
    private BingoParticipant getValidParticipant(@Nullable Player player) {
        if (player == null || this.game.isPaused()) {
            return null;
        } else if (!this.game.getSession().hasPlayer(player)) {
            return null;
        } else {
            BingoParticipant participant = this.game.getTeamManager().getPlayerAsParticipant(player);
            return participant != null && participant.getTeam() != null && !participant.getTeam().outOfTheGame ? participant : null;
        }
    }

    private void updateProgressFromEvent(BingoParticipant participant, BiFunction<GameTask, TaskProgressTracker.TaskProgress, Boolean> updateFunction) {
        Set<GameTask> tasksToRemove = new HashSet<>();

        for (GameTask task : this.progressMap.keySet()) {
            for (TaskProgressTracker.TaskProgress progress : this.progressMap.get(task)) {
                if (progress.participant.equals(participant) && updateFunction.apply(task, progress)) {
                    tasksToRemove.add(task);
                }
            }
        }

        tasksToRemove.forEach(this.progressMap::remove);
    }

    public static class TaskProgress {
        private final BingoParticipant participant;
        private final int progressStart;
        private int progressLeft;

        public TaskProgress(BingoParticipant participant, int progressAmount) {
            this.participant = participant;
            this.progressStart = progressAmount;
            this.progressLeft = this.progressStart;
        }

        public boolean isDone() {
            return this.progressLeft == 0;
        }

        public void addProgress(int amount) {
            this.progressLeft = Math.max(0, this.progressLeft - amount);
        }

        public void setProgress(int amount) {
            this.progressLeft = Math.max(0, this.progressStart - amount);
        }
    }
}
