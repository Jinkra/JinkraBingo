package io.github.steaf23.bingoreloaded.slatt;

import java.nio.file.Path;
import java.nio.file.Files;
import java.io.IOException;
import java.util.EnumSet;
import io.github.steaf23.bingoreloaded.settings.PlayerKit;
import io.github.steaf23.bingoreloaded.settings.BingoGamemode;
import io.github.steaf23.bingoreloaded.gui.inventory.EffectOptionFlags;
import io.github.steaf23.bingoreloaded.data.core.DataAccessor;
import io.github.steaf23.bingoreloaded.data.config.BingoOptions;
import io.github.steaf23.bingoreloaded.cards.CardSize;
import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.data.BingoCardData;
import io.github.steaf23.bingoreloaded.data.BingoSettingsData;
import io.github.steaf23.bingoreloaded.data.TaskListData;
import io.github.steaf23.bingoreloaded.data.TeamData;
import io.github.steaf23.bingoreloaded.settings.BingoSettings;
import io.github.steaf23.bingoreloaded.tasks.data.ItemTask;
import io.github.steaf23.bingoreloaded.tasks.data.TaskData;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class SlattItemListBootstrap {
    public static final String EVENT_PRESET = "SLATT_26ZNQ";
    public static final String LIST_NAME = "slatt_items";
    public static final String CARD_NAME = "slatt_card";
    public static final String FILE_NAME = "slatt_items.yml";

    private SlattItemListBootstrap() {
    }

    /** “普通模式”改叫“比分模式”。硬盘上的语言文件不会随插件更新，这里替它换掉；自己改过名字的不动。 */
    public static void renameRegularMode(BingoReloaded plugin) {
        Path file = plugin.getDataFolder().toPath().resolve("languages/zh_cn.yml");
        if (Files.exists(file)) {
            try {
                String text = Files.readString(file);
                String renamed = text.replace("regular: \"普通模式\"", "regular: \"比分模式\"");
                if (!renamed.equals(text)) {
                    Files.writeString(file, renamed);
                }
            } catch (IOException e) {
                plugin.getLogger().warning("改模式名称失败：" + e.getMessage());
            }
        }
    }

    public static void run(JavaPlugin plugin) {
        File file = new File(plugin.getDataFolder(), "slatt_items.yml");
        if (!file.exists()) {
            plugin.saveResource("slatt_items.yml", false);
        }

        if (!file.exists()) {
            ConsoleMessenger.error("SLATT: 找不到 slatt_items.yml,跳过物品列表初始化。");
        } else {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
            List<String> names = yaml.getStringList("items");
            if (names.isEmpty()) {
                ConsoleMessenger.error("SLATT: slatt_items.yml 里的 items 为空,跳过物品列表初始化。");
            } else {
                List<TaskData> tasks = new ArrayList<>();
                List<String> invalid = new ArrayList<>();

                for (String name : names) {
                    Material material = Material.matchMaterial(name.trim());
                    if (material != null && material.isItem()) {
                        tasks.add(new ItemTask(material, 1));
                    } else {
                        invalid.add(name);
                    }
                }

                if (!invalid.isEmpty()) {
                    ConsoleMessenger.warn(
                        "SLATT: 有 "
                            + invalid.size()
                            + " 个物品名无法识别,已跳过: "
                            + String.join(", ", invalid.subList(0, Math.min(10, invalid.size())))
                            + (invalid.size() > 10 ? " ..." : "")
                    );
                }

                if (tasks.isEmpty()) {
                    ConsoleMessenger.error("SLATT: 没有任何有效物品,跳过物品列表初始化。");
                } else {
                    TaskListData lists = new TaskListData();
                    int existing = lists.getTaskCount("slatt_items");
                    if (existing == tasks.size()) {
                        ConsoleMessenger.log(Component.text("SLATT: 物品列表 slatt_items 已是最新(" + existing + " 项)").color(NamedTextColor.GRAY));
                    } else {
                        lists.saveTasksFromGroup("slatt_items", new ArrayList<>(), tasks);
                        ConsoleMessenger.log(Component.text("SLATT: 已写入物品列表 slatt_items,共 " + tasks.size() + " 项").color(NamedTextColor.GREEN));
                    }

                    ensureCard(tasks.size());
                    ensureEventPreset();
                    pointDefaultPresetAtCard();
                }
            }
        }
    }

    public static void setupTeams() {
        TeamData teamData = new TeamData();
        Map<String, TeamData.TeamTemplate> existing = teamData.getTeams();
        if (existing.size() != SlattTeams.TEAM_IDS.size() || !existing.keySet().containsAll(SlattTeams.TEAM_IDS)) {
            for (String key : new ArrayList<>(existing.keySet())) {
                teamData.removeTeam(key);
            }

            for (SlattTeams.Template t : SlattTeams.TEMPLATES) {
                teamData.addTeam(t.id(), t.displayName(), t.color());
            }

            ConsoleMessenger.log(Component.text("SLATT: 已设置 " + SlattTeams.TEMPLATES.size() + " 支固定队伍").color(NamedTextColor.GREEN));
        }
    }

    /** 活动用的预设，没有就建一个，并设为默认。只做一次，之后在菜单里换默认不会被改回来。 */
    private static void ensureEventPreset() {
        DataAccessor presets = BingoReloaded.getDataAccessor("data/presets");
        if (presets.getBoolean("slatt_event_preset", false)) {
            return;
        }

        BingoSettingsData settingsData = new BingoSettingsData();
        if (!settingsData.getPresetNames().contains(EVENT_PRESET)) {
            settingsData.saveSettings(
                EVENT_PRESET,
                new BingoSettings(
                    "slatt_card",
                    BingoGamemode.REGULAR,
                    CardSize.X5,
                    0,
                    PlayerKit.HARDCORE,
                    EnumSet.noneOf(EffectOptionFlags.class),
                    4,
                    BingoSettings.CountdownType.DURATION,
                    40,
                    10,
                    false,
                    25,
                    false,
                    BingoReloaded.getInstance().config().getOptionValue(BingoOptions.SLATT_WIN_SCORE),
                    1
                )
            );
        }

        presets.setBoolean("slatt_event_preset", true);
        settingsData.setDefaultSettings(EVENT_PRESET);
        ConsoleMessenger.log(Component.text("SLATT: 默认预设 -> " + EVENT_PRESET).color(NamedTextColor.GREEN));
    }

    private static void pointDefaultPresetAtCard() {
        BingoSettingsData settingsData = new BingoSettingsData();
        String presetName = settingsData.getDefaultSettingsName();
        if (presetName.isEmpty()) {
            ConsoleMessenger.warn("SLATT: 没有默认预设，无法自动指向 slatt_card，请用 /autobingo <world> card slatt_card 手动设置。");
        } else {
            BingoSettings current = settingsData.getDefaultSettings();
            if (current == null) {
                ConsoleMessenger.warn("SLATT: 读不到默认预设 '" + presetName + "'，跳过卡片指向。");
            } else if (!"slatt_card".equals(current.card()) || current.maxTeamSize() != 4) {
                BingoSettings updated = new BingoSettings(
                    "slatt_card",
                    current.mode(),
                    current.size(),
                    current.seed(),
                    current.kit(),
                    current.effects(),
                    4,
                    current.countdownType(),
                    current.countdownDuration(),
                    current.hotswapGoal(),
                    current.expireHotswapTasks(),
                    current.completeGoal(),
                    current.differentCardPerTeam(),
                    current.winScore(),
                    current.lineGoal()
                );
                settingsData.saveSettings(presetName, updated);
                ConsoleMessenger.log(Component.text("SLATT: 默认预设 '" + presetName + "' 卡片 -> slatt_card，每队上限 -> 4").color(NamedTextColor.GREEN));
            }
        }
    }

    private static void ensureCard(int itemCount) {
        BingoCardData cards = new BingoCardData();
        if (!cards.getCardNames().contains("slatt_card") || !cards.getListNames("slatt_card").contains("slatt_items")) {
            cards.setList("slatt_card", "slatt_items", 36, 1);
            ConsoleMessenger.log(Component.text("SLATT: 已创建卡片 slatt_card -> slatt_items").color(NamedTextColor.GREEN));
        }
    }
}
