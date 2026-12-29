package io.github.steaf23.bingoreloaded.cards;

import io.github.steaf23.bingoreloaded.cards.hotswap.ExpiringHotswapTask;
import io.github.steaf23.bingoreloaded.cards.hotswap.HotswapTaskHolder;
import io.github.steaf23.bingoreloaded.cards.hotswap.SimpleHotswapTask;
import io.github.steaf23.bingoreloaded.data.BingoCardData;
import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.data.config.BingoConfigurationData;
import io.github.steaf23.bingoreloaded.event.BingoPlaySoundEvent;
import io.github.steaf23.bingoreloaded.gameloop.phase.BingoGame;
import io.github.steaf23.bingoreloaded.gui.inventory.card.HotswapCardMenu;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import io.github.steaf23.bingoreloaded.tasks.TaskGenerator;
import io.github.steaf23.bingoreloaded.tasks.data.ItemTask;
import io.github.steaf23.bingoreloaded.tasks.data.TaskData;
import io.github.steaf23.bingoreloaded.tasks.tracker.TaskProgressTracker;
import io.github.steaf23.bingoreloaded.util.CollectionHelper;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.jetbrains.annotations.NotNull;

public class HotswapTaskCard extends TaskCard {
    private final int winningScore;
    private final Random randomExpiryProvider = new Random();
    private final int minExpirationTime;
    private final int maxExpirationTime;
    private final int recoveryTimeSeconds;
    private final boolean showExpirationAsDurability;
    private final boolean expireTasksAutomatically;
    private final List<HotswapTaskHolder> taskHolders = new ArrayList<>();
    private Supplier<GameTask> bingoTaskGenerator;
    private final List<GameTask> completedTasks = new ArrayList<>();
    private final BingoCardData cardData;
    private final BingoGame game;
    private final TaskProgressTracker progressTracker;
    private final List<TaskData> randomTasks;

    public HotswapTaskCard(
        @NotNull HotswapCardMenu menu,
        CardSize size,
        BingoGame game,
        TaskProgressTracker progressTracker,
        int winningScore,
        BingoConfigurationData.HotswapConfig config
    ) {
        super(menu, size);
        this.bingoTaskGenerator = () -> null;
        this.cardData = new BingoCardData();
        this.game = game;
        this.progressTracker = progressTracker;
        this.minExpirationTime = config.minimumExpiration();
        this.maxExpirationTime = config.maximumExpiration();
        this.recoveryTimeSeconds = config.recoveryTime();
        this.showExpirationAsDurability = config.showExpirationAsDurability() && game.getSettings().expireHotswapTasks();
        this.randomTasks = new ArrayList<>();
        this.expireTasksAutomatically = game.getSettings().expireHotswapTasks();
        game.getTimer().addNotifier(this::updateTaskExpiration);
        this.winningScore = game.getSettings().useScoreAsWinCondition() ? winningScore : -1;
        Component[] description = new Component[0];
        if (this.expireTasksAutomatically) {
            description = BingoMessage.INFO_HOTSWAP_DESC_EXPIRE.asMultiline(Component.text(game.getSettings().countdownDuration()));
        }
        Component[] extraDescription = switch (game.getSettings().countdownType()) {
            case DISABLED -> BingoMessage.INFO_HOTSWAP_DESC_SCORE.asMultiline(Component.text(game.getSettings().hotswapGoal()));
            case DURATION -> BingoMessage.INFO_HOTSWAP_DESC_TIME.asMultiline();
            case TIME_LIMIT -> BingoMessage.INFO_HOTSWAP_DESC_ANY.asMultiline(Component.text(game.getSettings().hotswapGoal()));
        };
        menu.setInfo(BingoMessage.INFO_HOTSWAP_NAME.asPhrase(), CollectionHelper.concatWithArrayCopy(description, extraDescription));
    }

    @Override
    public boolean hasTeamWon(@NotNull BingoTeam team) {
        return this.winningScore == -1 ? false : this.getCompleteCount(team) >= this.winningScore;
    }

    public HotswapTaskCard copy() {
        return this;
    }

    @Override
    public boolean canGenerateSeparateCards() {
        return false;
    }

    @Override
    public void generateCard(TaskGenerator.GeneratorSettings settings) {
        super.generateCard(settings);
        if (settings.seed() != 0) {
            this.randomExpiryProvider.setSeed((long)settings.seed());
        }

        this.bingoTaskGenerator = () -> {
            if (this.randomTasks.isEmpty()) {
                this.randomTasks.addAll(this.cardData.getAllTasks(settings.cardName(), settings.includeStatistics(), settings.includeAdvancements()));
                this.randomTasks.removeIf(data -> {
                    for (GameTask task : this.getTasks()) {
                        if (task.data.isTaskEqual(data)) {
                            return true;
                        }
                    }

                    return false;
                });
                Collections.shuffle(this.randomTasks, this.randomExpiryProvider);
            }

            return this.randomTasks.isEmpty()
                ? new GameTask(new ItemTask(Material.DIRT, 1), settings.displayMode())
                : new GameTask(this.randomTasks.removeLast(), settings.displayMode());
        };
    }

    @Override
    public void setTasks(List<GameTask> tasks) {
        this.taskHolders.clear();
        if (this.expireTasksAutomatically) {
            for (GameTask task : tasks) {
                int expirationTime = this.randomExpiryProvider.nextInt(this.minExpirationTime * 60, this.maxExpirationTime * 60 + 1);
                this.taskHolders.add(new ExpiringHotswapTask(task, expirationTime, this.recoveryTimeSeconds, this.showExpirationAsDurability));
            }
        } else {
            for (GameTask task : tasks) {
                this.taskHolders.add(new SimpleHotswapTask(task, this.recoveryTimeSeconds));
            }
        }

        ((HotswapCardMenu)this.menu).updateTaskHolders(this.taskHolders);
    }

    @Override
    public void handleTaskCompleted(BingoParticipant player, GameTask task, long timeSeconds) {
        this.completedTasks.add(task);
    }

    @Override
    public List<GameTask> getTasks() {
        return this.taskHolders.stream().map(HotswapTaskHolder::getTask).toList();
    }

    public List<HotswapTaskHolder> getTaskHolders() {
        return this.taskHolders;
    }

    public void updateTaskExpiration(long timeElapsed) {
        int idx = 0;
        int taskExpiredCount = 0;
        int taskRecoveredCount = 0;
        GameTask lastExpiredTask = null;
        GameTask lastRecoverdTask = null;

        for (HotswapTaskHolder holder : this.taskHolders) {
            if (!holder.isRecovering() && holder.getTask().isCompleted()) {
                holder.startRecovering();
            } else {
                holder.updateTaskTime();
                if (holder.getCurrentTime() <= 0) {
                    if (holder.isRecovering()) {
                        taskRecoveredCount++;
                        GameTask newTask = this.bingoTaskGenerator.get();
                        if (newTask == null) {
                            ConsoleMessenger.bug("Cannot generate new task for hot-swap", this);
                        }

                        lastRecoverdTask = newTask;
                        if (this.expireTasksAutomatically) {
                            int expirationTime = this.randomExpiryProvider.nextInt(this.minExpirationTime, this.maxExpirationTime + 1) * 60;
                            this.taskHolders
                                .set(idx, new ExpiringHotswapTask(newTask, expirationTime, this.recoveryTimeSeconds, this.showExpirationAsDurability));
                        } else {
                            this.taskHolders.set(idx, new SimpleHotswapTask(newTask, this.recoveryTimeSeconds));
                        }

                        this.progressTracker.startTrackingTask(newTask);
                    } else {
                        taskExpiredCount++;
                        lastExpiredTask = holder.getTask();
                        holder.getTask().setVoided(true);
                        holder.startRecovering();
                        this.progressTracker.removeTask(holder.getTask());
                    }
                }
            }

            // 每一格都要数到，否则换新任务时会换错格子
            idx++;
        }

        if (taskExpiredCount > 0) {
            BingoPlaySoundEvent event = new BingoPlaySoundEvent(this.game.getSession(), Sound.ITEM_FIRECHARGE_USE);
            Bukkit.getPluginManager().callEvent(event);
            if (taskExpiredCount == 1) {
                GameTask taskToSend = lastExpiredTask;
                this.game
                    .getActionBar()
                    .requestMessage(
                        p -> Component.text()
                                .decorate(TextDecoration.BOLD)
                                .append(BingoMessage.HOTSWAP_SINGLE_EXPIRED.asPhrase(taskToSend.data.getName()).color(TextColor.fromHexString("#e85e21")))
                                .build(),
                        1,
                        3
                    );
            } else {
                this.game
                    .getActionBar()
                    .requestMessage(
                        p -> Component.text()
                                .decorate(TextDecoration.BOLD)
                                .append(BingoMessage.HOTSWAP_MULTIPLE_EXPIRED.asPhrase().color(TextColor.fromHexString("#e85e21")))
                                .build(),
                        1,
                        3
                    );
            }
        }

        if (taskRecoveredCount > 0) {
            BingoPlaySoundEvent event = new BingoPlaySoundEvent(this.game.getSession(), Sound.ENTITY_PLAYER_LEVELUP);
            Bukkit.getPluginManager().callEvent(event);
            if (taskRecoveredCount == 1) {
                GameTask taskToSend = lastRecoverdTask;
                this.game
                    .getActionBar()
                    .requestMessage(
                        p -> Component.text()
                                .decorate(TextDecoration.BOLD)
                                .append(BingoMessage.HOTSWAP_SINGLE_ADDED.asPhrase(taskToSend.data.getName()).color(TextColor.fromHexString("#5cb1ff")))
                                .build(),
                        2,
                        3
                    );
            } else {
                this.game
                    .getActionBar()
                    .requestMessage(
                        p -> Component.text()
                                .decorate(TextDecoration.BOLD)
                                .append(BingoMessage.HOTSWAP_MULTIPLE_ADDED.asPhrase().color(TextColor.fromHexString("#5cb1ff")))
                                .build(),
                        1,
                        3
                    );
            }
        }

        ((HotswapCardMenu)this.menu).updateTaskHolders(this.taskHolders);
    }

    @Override
    public int getCompleteCount(@NotNull BingoTeam team) {
        return (int)this.completedTasks
            .stream()
            .filter(task -> task.isCompletedBy(team))
            .count();
    }

    @Override
    public int getCompleteCount(@NotNull BingoParticipant participant) {
        return (int)this.completedTasks
            .stream()
            .filter(t -> t.getCompletedBy().isPresent() && t.getCompletedBy().get().getId().equals(participant.getId()))
            .count();
    }
}
