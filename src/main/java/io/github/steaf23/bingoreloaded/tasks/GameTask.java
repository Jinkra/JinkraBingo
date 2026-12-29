package io.github.steaf23.bingoreloaded.tasks;

import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.gui.inventory.item.TaskItemAction;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.tasks.data.AdvancementTask;
import io.github.steaf23.bingoreloaded.tasks.data.ItemTask;
import io.github.steaf23.bingoreloaded.tasks.data.StatisticTask;
import io.github.steaf23.bingoreloaded.tasks.data.TaskData;
import io.github.steaf23.bingoreloaded.util.timer.GameTimer;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import io.github.steaf23.playerdisplay.util.PDCHelper;
import io.papermc.paper.advancement.AdvancementDisplay;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.TextComponent.Builder;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public class GameTask {
    private BingoParticipant completedBy;
    /** 完成那一刻的队伍；完成者之后离队，这里也不变。 */
    private BingoTeam completedTeam;
    public long completedAt;
    private boolean voided;
    public final GameTask.TaskType type;
    public final TaskData data;
    public final Material material;
    public final boolean glowing;
    public final GameTask.TaskDisplayMode displayMode;

    public GameTask(TaskData data, GameTask.TaskDisplayMode displayMode) {
        this.data = data;
        this.completedBy = null;
        this.voided = false;
        this.completedAt = -1L;
        this.displayMode = displayMode;
        switch (data) {
            case ItemTask itemTask:
                this.type = GameTask.TaskType.ITEM;
                this.material = itemTask.material();
                this.glowing = false;
                break;
            case AdvancementTask advancementTask:
                this.type = GameTask.TaskType.ADVANCEMENT;
                AdvancementDisplay display = advancementTask.advancement().getDisplay();
                if (display != null && displayMode != GameTask.TaskDisplayMode.NON_ITEMS_SIMILAR) {
                    this.material = advancementTask.advancement().getDisplay().icon().getType();
                } else {
                    this.material = Material.FILLED_MAP;
                }

                this.glowing = true;
                break;
            case StatisticTask statTask:
                this.type = GameTask.TaskType.STATISTIC;
                if (displayMode == GameTask.TaskDisplayMode.NON_ITEMS_SIMILAR) {
                    this.material = Material.GLOBE_BANNER_PATTERN;
                } else {
                    this.material = BingoStatistic.getMaterial(statTask.statistic());
                }

                this.glowing = true;
                break;
            case null, default:
                ConsoleMessenger.bug("This Type of data is not supported by BingoTask: '" + data + "'!", this);
                this.type = GameTask.TaskType.ITEM;
                this.glowing = false;
                this.material = Material.BEDROCK;
                break;
        }
    }

    public void setVoided(boolean value) {
        this.voided = value;
    }

    public boolean isVoided() {
        return this.voided;
    }

    public boolean isCompleted() {
        return this.completedBy != null;
    }

    public ItemTemplate toItem() {
        ItemTemplate item;
        if (this.isVoided()) {
            item = new ItemTemplate(Material.STRUCTURE_VOID, null);
            Component[] addedDesc = BingoMessage.VOIDED.asMultiline(NamedTextColor.DARK_GRAY);
            item.setName(this.getName());
            item.setLore(addedDesc);
            item.setGlowing(true);
        } else if (this.isCompleted()) {
            Material completeMaterial = Material.LIME_STAINED_GLASS_PANE;
            String timeString = GameTimer.getTimeAsString(this.completedAt);
            Component[] desc = BingoMessage.COMPLETED_LORE
                .asMultiline(
                    NamedTextColor.DARK_PURPLE,
                    this.completedBy
                        .getDisplayName()
                        .color(this.completedTeam == null ? NamedTextColor.WHITE : this.completedTeam.getColor())
                        .decorate(TextDecoration.BOLD)
                        .decorate(TextDecoration.ITALIC),
                    ((TextComponent)Component.text(timeString).color(NamedTextColor.GOLD)).decorate(TextDecoration.ITALIC)
                );
            item = new ItemTemplate(completeMaterial, this.getName(), desc);
        } else {
            item = new ItemTemplate(this.material, this.data.getName(), this.data.getItemDescription());
            item.setAmount(Math.min(64, this.data.getRequiredAmount()));
        }

        item.addMetaModifier(meta -> {
            PersistentDataContainer pdcData = meta.getPersistentDataContainer();
            pdcData = this.data.pdcSerialize(pdcData);
            pdcData.set(getTaskDataKey("type"), PersistentDataType.STRING, this.type.name());
            pdcData.set(getTaskDataKey("voided"), PersistentDataType.BYTE, (byte)(this.voided ? 1 : 0));
            pdcData.set(getTaskDataKey("completed_at"), PersistentDataType.LONG, this.completedAt);
            if (this.isCompleted()) {
                pdcData.set(getTaskDataKey("completed_by"), PersistentDataType.STRING, this.completedBy.getId().toString());
            } else {
                pdcData.set(getTaskDataKey("completed_by"), PersistentDataType.STRING, "");
            }

            return meta;
        });
        if ((this.glowing || this.isCompleted()) && !this.isVoided()) {
            item.setGlowing(true);
        }

        item.setAction(new TaskItemAction(this));
        return item;
    }

    @Nullable
    public static GameTask fromItem(ItemStack in) {
        PersistentDataContainer pdcData = in.getItemMeta().getPersistentDataContainer();
        boolean voided = pdcData.getOrDefault(getTaskDataKey("voided"), PersistentDataType.BYTE, Byte.valueOf((byte)0)) != 0;
        UUID completedByUUID = null;
        String idStr = pdcData.getOrDefault(getTaskDataKey("completed_by"), PersistentDataType.STRING, "");
        long timeStr = pdcData.getOrDefault(getTaskDataKey("completed_at"), PersistentDataType.LONG, Long.valueOf(-1L));
        if (!idStr.isEmpty()) {
            completedByUUID = UUID.fromString(idStr);
        }

        String typeStr = pdcData.getOrDefault(getTaskDataKey("type"), PersistentDataType.STRING, "");
        if (typeStr.isEmpty()) {
            ConsoleMessenger.log("Cannot create a valid task from this item stack!");
            return null;
        } else {
            GameTask.TaskType type = GameTask.TaskType.valueOf(typeStr);

            GameTask task = switch (type) {
                case STATISTIC -> new GameTask(StatisticTask.fromPdc(pdcData), GameTask.TaskDisplayMode.NON_ITEMS_UNIQUE);
                case ADVANCEMENT -> new GameTask(AdvancementTask.fromPdc(pdcData), GameTask.TaskDisplayMode.NON_ITEMS_UNIQUE);
                default -> new GameTask(ItemTask.fromPdc(pdcData), GameTask.TaskDisplayMode.NON_ITEMS_UNIQUE);
            };
            task.voided = voided;
            task.completedAt = timeStr;
            return task;
        }
    }

    public static NamespacedKey getTaskDataKey(String property) {
        return PDCHelper.createKey("task." + property);
    }

    public boolean complete(BingoParticipant participant, long gameTime) {
        if (!this.isCompleted() && !this.isVoided()) {
            this.completedBy = participant;
            this.completedTeam = participant.getTeam();
            this.completedAt = gameTime;
            return true;
        } else {
            return false;
        }
    }

    /** 撤销完成。 */
    public void reset() {
        this.completedBy = null;
        this.completedTeam = null;
        this.completedAt = -1L;
    }

    public GameTask copy() {
        return new GameTask(this.data, this.displayMode);
    }

    public Optional<BingoParticipant> getCompletedBy() {
        return Optional.ofNullable(this.completedBy);
    }

    public Optional<BingoTeam> getCompletedTeam() {
        return Optional.ofNullable(this.completedTeam);
    }

    public boolean isCompletedBy(BingoTeam team) {
        return this.completedTeam != null && this.completedTeam.equals(team);
    }

    public Component getName() {
        if (this.isVoided()) {
            Builder nameBuilder = Component.text().color(NamedTextColor.DARK_GRAY).decorate(TextDecoration.STRIKETHROUGH);
            nameBuilder.append(Component.text("A").decorate(TextDecoration.OBFUSCATED));
            nameBuilder.append(this.data.getName().color(NamedTextColor.DARK_GRAY));
            nameBuilder.append(Component.text("A").decorate(TextDecoration.OBFUSCATED));
            return nameBuilder.build();
        } else if (this.isCompleted()) {
            Builder nameBuilder = Component.text().color(NamedTextColor.GRAY).decorate(TextDecoration.STRIKETHROUGH);
            nameBuilder.append(this.data.getName());
            return nameBuilder.build();
        } else {
            return this.data.getName();
        }
    }

    public static enum TaskDisplayMode {
        NON_ITEMS_SIMILAR,
        NON_ITEMS_UNIQUE;
    }

    public static enum TaskType {
        ITEM,
        STATISTIC,
        ADVANCEMENT;
    }
}
