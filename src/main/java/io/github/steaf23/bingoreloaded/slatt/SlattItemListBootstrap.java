package io.github.steaf23.bingoreloaded.slatt;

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
    public static final String LIST_NAME = "slatt_items";
    public static final String CARD_NAME = "slatt_card";
    public static final String FILE_NAME = "slatt_items.yml";

    private SlattItemListBootstrap() {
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
                    current.differentCardPerTeam()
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
