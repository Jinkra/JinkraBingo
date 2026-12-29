package io.github.steaf23.bingoreloaded.data;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.cards.CardSize;
import io.github.steaf23.bingoreloaded.data.core.configuration.YamlDataAccessor;
import io.github.steaf23.bingoreloaded.data.core.helper.SerializablePlayer;
import io.github.steaf23.bingoreloaded.data.core.tag.TagDataAccessor;
import io.github.steaf23.bingoreloaded.data.core.tag.TagDataType;
import io.github.steaf23.bingoreloaded.gui.inventory.EffectOptionFlags;
import io.github.steaf23.bingoreloaded.gui.inventory.item.SerializableItem;
import io.github.steaf23.bingoreloaded.settings.BingoGamemode;
import io.github.steaf23.bingoreloaded.settings.BingoSettings;
import io.github.steaf23.bingoreloaded.settings.PlayerKit;
import io.github.steaf23.bingoreloaded.tasks.BingoStatistic;
import io.github.steaf23.bingoreloaded.tasks.data.AdvancementTask;
import io.github.steaf23.bingoreloaded.tasks.data.ItemTask;
import io.github.steaf23.bingoreloaded.tasks.data.StatisticTask;
import io.github.steaf23.bingoreloaded.tasks.data.TaskData;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.io.File;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Statistic;
import org.bukkit.advancement.Advancement;
import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.configuration.serialization.ConfigurationSerialization;
import org.bukkit.configuration.serialization.SerializableAs;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

public class DataUpdaterV1 {
    private final BingoReloaded plugin;

    public DataUpdaterV1(BingoReloaded plugin) {
        this.plugin = plugin;
    }

    public void update() {
        this.updateCards();
        this.updateKits();
        this.updateLists("data/lists_1_21");
        this.updateStats();
        this.updatePlayers();
        this.updatePresets();
        this.updateTeams();
        this.updateScoreboards();
        this.updatePlaceholders();
    }

    private void updatePresets() {
        if (new File(this.plugin.getDataFolder(), "data/presets.yml").exists() && !new File(this.plugin.getDataFolder(), "data/presets.nbt").exists()) {
            ConfigurationSerialization.registerClass(DataUpdaterV1.OldBingoSettings.class);
            YamlDataAccessor yamlData = new YamlDataAccessor(this.plugin, "data/presets");
            TagDataAccessor tagData = new TagDataAccessor(this.plugin, "data/presets");
            yamlData.load();

            for (String key : yamlData.getKeys()) {
                if (key.equals("default")) {
                    tagData.setString("default", yamlData.getString("default", "default_settings"));
                } else {
                    DataUpdaterV1.OldBingoSettings oldSettings = yamlData.getSection().getSerializable(key, DataUpdaterV1.OldBingoSettings.class);
                    if (oldSettings != null) {
                        tagData.setSerializable(
                            "presets." + key,
                            BingoSettings.class,
                            new BingoSettings(
                                oldSettings.card(),
                                oldSettings.mode(),
                                oldSettings.size(),
                                oldSettings.seed(),
                                oldSettings.kit(),
                                oldSettings.effects(),
                                oldSettings.maxTeamSize(),
                                oldSettings.enableCountdown() ? BingoSettings.CountdownType.DURATION : BingoSettings.CountdownType.DISABLED,
                                oldSettings.countdownDuration(),
                                oldSettings.hotswapGoal(),
                                true,
                                oldSettings.size.fullCardSize,
                                false,
                                20,
                                1
                            )
                        );
                    }
                }
            }

            tagData.saveChanges();
            ConfigurationSerialization.unregisterClass(DataUpdaterV1.OldBingoSettings.class);
            ConsoleMessenger.log(
                Component.text("Found outdated settings preset configuration file and updated it to new format (V2 -> V3)").color(NamedTextColor.GOLD)
            );
        }
    }

    private void updatePlayers() {
        if (new File(this.plugin.getDataFolder(), "data/players.yml").exists() && !new File(this.plugin.getDataFolder(), "data/players.nbt").exists()) {
            ConfigurationSerialization.registerClass(DataUpdaterV1.OldPlayer.class);
            YamlDataAccessor yamlData = new YamlDataAccessor(this.plugin, "data/players");
            TagDataAccessor tagData = new TagDataAccessor(this.plugin, "data/players");
            yamlData.load();

            for (String id : yamlData.getKeys()) {
                DataUpdaterV1.OldPlayer player = yamlData.getSection().getSerializable(id, DataUpdaterV1.OldPlayer.class);
                if (player != null) {
                    SerializablePlayer newPlayer = new SerializablePlayer();
                    newPlayer.pluginVersion = player.pluginVersion();
                    newPlayer.location = player.location();
                    newPlayer.playerId = player.playerId();
                    newPlayer.health = player.health();
                    newPlayer.hunger = player.hunger();
                    newPlayer.gamemode = player.mode();
                    newPlayer.spawnPoint = player.spawn();
                    newPlayer.xpLevel = player.xpLevel();
                    newPlayer.xpPoints = player.xpPoints();
                    newPlayer.inventory = player.inventory();
                    newPlayer.enderInventory = player.enderInventory();
                    tagData.setSerializable(id, SerializablePlayer.class, newPlayer);
                }
            }

            tagData.saveChanges();
            ConfigurationSerialization.unregisterClass(DataUpdaterV1.OldPlayer.class);
            ConsoleMessenger.log(
                Component.text("Found outdated stored-players configuration file and updated it to new format (V2 -> V3)").color(NamedTextColor.GOLD)
            );
        }
    }

    private void updateStats() {
        if (new File(this.plugin.getDataFolder(), "data/player_stats.yml").exists() && !new File(this.plugin.getDataFolder(), "data/player_stats.nbt").exists()
            )
         {
            YamlDataAccessor yamlData = new YamlDataAccessor(this.plugin, "data/player_stats");
            TagDataAccessor tagData = new TagDataAccessor(this.plugin, "data/player_stats");
            yamlData.load();

            for (String id : yamlData.getKeys()) {
                tagData.setString(id, yamlData.getString(id, "0;0;0;0;0"));
            }

            tagData.saveChanges();
            ConsoleMessenger.log(
                Component.text("Found outdated player stats configuration file and updated it to new format (V2 -> V3)").color(NamedTextColor.GOLD)
            );
        }
    }

    private void updateLists(String filename) {
        if (new File(this.plugin.getDataFolder(), filename + ".yml").exists() && !new File(this.plugin.getDataFolder(), filename + ".nbt").exists()) {
            ConfigurationSerialization.registerClass(DataUpdaterV1.OldItemTask.class);
            ConfigurationSerialization.registerClass(DataUpdaterV1.OldStatistic.class);
            ConfigurationSerialization.registerClass(DataUpdaterV1.OldStatisticTask.class);
            ConfigurationSerialization.registerClass(DataUpdaterV1.OldAdvancementTask.class);
            YamlDataAccessor yamlData = new YamlDataAccessor(this.plugin, filename);
            TagDataAccessor tagData = new TagDataAccessor(this.plugin, filename);
            yamlData.load();

            for (String list : yamlData.getKeys()) {
                tagData.setInt(list + ".size", yamlData.getInt(list + ".size", 0));
                List<Object> tasks = (List<Object>)yamlData.getSection().getList(list + ".tasks");
                if (tasks != null) {
                    List<TaskData> newTasks = new ArrayList<>();

                    for (Object task : tasks) {
                        if (task instanceof DataUpdaterV1.OldItemTask itemTask) {
                            newTasks.add(new ItemTask(itemTask.item, itemTask.count));
                        }

                        if (task instanceof DataUpdaterV1.OldStatisticTask statisticTask) {
                            newTasks.add(
                                new StatisticTask(
                                    new BingoStatistic(statisticTask.statistic.stat, statisticTask.statistic.entity, statisticTask.statistic.material),
                                    statisticTask.count
                                )
                            );
                        }

                        if (task instanceof DataUpdaterV1.OldAdvancementTask advancementTask) {
                            newTasks.add(new AdvancementTask(advancementTask.advancement));
                        }
                    }

                    tagData.setSerializableList(list + ".tasks", TaskData.class, newTasks);
                }
            }

            tagData.saveChanges();
            ConfigurationSerialization.unregisterClass(DataUpdaterV1.OldItemTask.class);
            ConfigurationSerialization.unregisterClass(DataUpdaterV1.OldStatistic.class);
            ConfigurationSerialization.unregisterClass(DataUpdaterV1.OldStatisticTask.class);
            ConfigurationSerialization.unregisterClass(DataUpdaterV1.OldAdvancementTask.class);
            ConsoleMessenger.log(Component.text("Found outdated list configuration file and updated it to new format (V2 -> V3)").color(NamedTextColor.GOLD));
        }
    }

    private void updateCards() {
        if (new File(this.plugin.getDataFolder(), "data/cards.yml").exists() && !new File(this.plugin.getDataFolder(), "data/cards.nbt").exists()) {
            YamlDataAccessor yamlData = new YamlDataAccessor(this.plugin, "data/cards");
            TagDataAccessor tagData = new TagDataAccessor(this.plugin, "data/cards");
            yamlData.load();

            for (String cardName : yamlData.getKeys()) {
                for (String listName : yamlData.getStorage(cardName).getKeys()) {
                    tagData.setByte(cardName + "." + listName + ".min", (byte)yamlData.getInt(cardName + "." + listName + ".min", -1));
                    tagData.setByte(cardName + "." + listName + ".max", (byte)yamlData.getInt(cardName + "." + listName + ".max", -1));
                }
            }

            tagData.saveChanges();
            ConsoleMessenger.log(Component.text("Found outdated card configuration file and updated it to new format (V2 -> V3)").color(NamedTextColor.GOLD));
        }
    }

    private void updateKits() {
        if (new File(this.plugin.getDataFolder(), "data/kits.yml").exists() && !new File(this.plugin.getDataFolder(), "data/kits.nbt").exists()) {
            ConfigurationSerialization.registerClass(DataUpdaterV1.OldMenuItem.class);
            ConfigurationSerialization.registerClass(DataUpdaterV1.OldCustomKit.class);
            YamlDataAccessor yamlData = new YamlDataAccessor(this.plugin, "data/kits");
            TagDataAccessor tagData = new TagDataAccessor(this.plugin, "data/kits");
            yamlData.load();

            for (String kit : yamlData.getKeys()) {
                DataUpdaterV1.OldCustomKit oldKit = yamlData.getSection().getSerializable(kit, DataUpdaterV1.OldCustomKit.class);
                if (oldKit != null) {
                    tagData.setByte(kit + ".kit_id", (byte)oldKit.kitId);
                    tagData.setByte(kit + ".card_slot", (byte)oldKit.cardSlot);
                    tagData.setString(kit + ".name", oldKit.name);
                    tagData.setSerializableList(
                        kit + ".items", SerializableItem.class, oldKit.items.stream().map(old -> new SerializableItem(old.slot, old.stack)).toList()
                    );
                }
            }

            tagData.saveChanges();
            ConfigurationSerialization.unregisterClass(DataUpdaterV1.OldMenuItem.class);
            ConfigurationSerialization.unregisterClass(DataUpdaterV1.OldCustomKit.class);
            ConsoleMessenger.log(Component.text("Found outdated kit configuration file and updated it to new format (V2 -> V3)").color(NamedTextColor.GOLD));
        }
    }

    private void updateTeams() {
        if (new File(this.plugin.getDataFolder(), "data/teams.yml").exists() && !new File(this.plugin.getDataFolder(), "data/teams.nbt").exists()) {
            ConfigurationSerialization.registerClass(DataUpdaterV1.OldTeamTemplate.class);
            YamlDataAccessor yamlData = new YamlDataAccessor(this.plugin, "data/teams");
            TagDataAccessor tagData = new TagDataAccessor(this.plugin, "data/teams");
            yamlData.load();

            for (String key : yamlData.getKeys()) {
                DataUpdaterV1.OldTeamTemplate template = yamlData.getSection().getSerializable(key, DataUpdaterV1.OldTeamTemplate.class);
                if (template != null) {
                    tagData.setSerializable(
                        key, TeamData.TeamTemplate.class, new TeamData.TeamTemplate(template.name(), TextColor.fromHexString(template.hexColor()))
                    );
                }
            }

            tagData.saveChanges();
            ConfigurationSerialization.unregisterClass(DataUpdaterV1.OldTeamTemplate.class);
            ConsoleMessenger.log(Component.text("Found outdated teams configuration file and updated it to new format (V2 -> V3)").color(NamedTextColor.GOLD));
        }
    }

    private void updateTextures() {
        YamlDataAccessor yamlData = new YamlDataAccessor(this.plugin, "data/textures");
        TagDataAccessor tagData = new TagDataAccessor(this.plugin, "data/textures");
        yamlData.load();

        for (String texture : yamlData.getKeys()) {
            ConsoleMessenger.log(yamlData.getString(texture + ".char", ""));
            ConsoleMessenger.log(yamlData.getInt(texture + ".texture_end", -1) + "");
            tagData.setString(texture + ".char", yamlData.getString(texture + ".char", ""));
            tagData.setInt(texture + ".texture_end", yamlData.getInt(texture + ".texture_end", -1));
            if (yamlData.contains(texture + ".menu_offset")) {
                tagData.setInt(texture + ".menu_offset", yamlData.getInt(texture + ".menu_offset", -1));
            }
        }

        tagData.saveChanges();
    }

    private void updateScoreboards() {
        YamlDataAccessor yamlData = new YamlDataAccessor(this.plugin, "scoreboards");
        yamlData.load();
        String version = yamlData.getString("version", "");
        if (version.isEmpty()) {
            yamlData.setString("version", "3.0.1");
            this.updateBoard("lobby", yamlData);
            this.updateBoard("game", yamlData);
            yamlData.saveChanges();
            ConsoleMessenger.log(Component.text("Found outdated scoreboards file and updated it to new format (V2 -> V3)").color(NamedTextColor.GOLD));
        }
    }

    @NotNull
    private String updateConfigString(@NotNull String input) {
        input = input.replace("&", "§");
        Component legacyComponent = LegacyComponentSerializer.legacySection().deserialize(input);
        String legacyMini = MiniMessage.miniMessage().serialize(legacyComponent);
        legacyMini = BingoMessage.replaceColors(legacyMini, color -> "<" + color + ">");
        legacyMini = BingoMessage.convertSmallCaps(legacyMini);
        return BingoMessage.replaceSubstitutionTags(legacyMini);
    }

    private void updateBoard(String boardName, YamlDataAccessor data) {
        String title = data.getString(boardName + ".title", "");
        List<String> sideBar = data.getList(boardName + ".sidebar", TagDataType.STRING);
        sideBar.replaceAll(this::updateConfigString);
        data.setString(boardName + ".title", this.updateConfigString(title));
        data.setList(boardName + ".sidebar", TagDataType.STRING, sideBar);
    }

    private void updatePlaceholders() {
        YamlDataAccessor yamlData = new YamlDataAccessor(this.plugin, "placeholders");
        yamlData.load();
        String version = yamlData.getString("version", "");
        if (version.isEmpty()) {
            yamlData.setString("version", this.plugin.getPluginMeta().getVersion());

            for (String placeholder : yamlData.getStorage("placeholders").getKeys()) {
                String format = this.updateConfigString(yamlData.getString("placeholders." + placeholder + ".format", ""));
                yamlData.setString("placeholders." + placeholder + ".format", format);
            }

            yamlData.setString("placeholders.setting_hotswap_expiration.format", "{0}");
            yamlData.setComment(
                "placeholders.setting_hotswap_expiration.format",
                List.of(
                    "The currently selected settings to determine if hotswap tasks should expire automatically, \"true\" or \"false\" depending on the value."
                )
            );
            yamlData.setString("placeholders.setting_complete_winscore.format", "{0}");
            yamlData.setComment(
                "placeholders.setting_complete_winscore.format", List.of("The currently selected score to win complete-all, '-' if countdown is enabled.")
            );
            yamlData.setString("placeholders.created_session_.format", "{0}");
            yamlData.setComment(
                "placeholders.created_session_.format",
                List.of(
                    "Returns formatted session name with session_name format if the session has been created and an empty string if it has not.",
                    "Example usage: %bingoreloaded_created_session_My world% (returns My world if the session \"My world\" has been created)"
                )
            );
            yamlData.saveChanges();
            ConsoleMessenger.log(Component.text("Found outdated placeholders file and updated it to new format (V2 -> V3)").color(NamedTextColor.GOLD));
        }
    }

    @SerializableAs("Bingo.AdvancementTask")
    public static record OldAdvancementTask(Advancement advancement) implements ConfigurationSerializable {
        @NotNull
        @Override
        public Map<String, Object> serialize() {
            return Map.of();
        }

        public static DataUpdaterV1.OldAdvancementTask deserialize(Map<String, Object> values) {
            NamespacedKey advancementKey = NamespacedKey.fromString((String)values.get("advancement"));
            if (advancementKey == null) {
                return new DataUpdaterV1.OldAdvancementTask(null);
            } else {
                Advancement advancement = Registry.ADVANCEMENT.get(advancementKey);
                return new DataUpdaterV1.OldAdvancementTask(advancement);
            }
        }
    }

    @SerializableAs("BingoSettings")
    public static record OldBingoSettings(
        String card,
        BingoGamemode mode,
        CardSize size,
        int seed,
        PlayerKit kit,
        EnumSet<EffectOptionFlags> effects,
        int maxTeamSize,
        boolean enableCountdown,
        int countdownDuration,
        int hotswapGoal
    ) implements ConfigurationSerializable {
        @NotNull
        @Override
        public Map<String, Object> serialize() {
            return Map.of();
        }

        public static DataUpdaterV1.OldBingoSettings deserialize(Map<String, Object> data) {
            EnumSet<EffectOptionFlags> result = EnumSet.noneOf(EffectOptionFlags.class);
            ((List<String>)data.get("effects")).forEach(entry -> result.add(Enum.valueOf(EffectOptionFlags.class, entry)));
            return new DataUpdaterV1.OldBingoSettings(
                (String)data.get("card"),
                BingoGamemode.fromDataString((String)data.get("mode")),
                CardSize.fromWidth((Integer)data.get("size")),
                (Integer)data.get("seed"),
                PlayerKit.fromConfig((String)data.get("kit")),
                result,
                (Integer)data.get("team_size"),
                (Boolean)data.get("countdown"),
                (Integer)data.get("duration"),
                (Integer)data.getOrDefault("hotswap_goal", 10)
            );
        }
    }

    @SerializableAs("Bingo.CustomKit")
    public static record OldCustomKit(int cardSlot, int kitId, String name, List<DataUpdaterV1.OldMenuItem> items) implements ConfigurationSerializable {
        @NotNull
        @Override
        public Map<String, Object> serialize() {
            return Map.of();
        }

        public static DataUpdaterV1.OldCustomKit deserialize(Map<String, Object> values) {
            int slot = (Integer)values.get("slot");
            int cardSlot = (Integer)values.get("card_slot");
            String name = (String)values.get("name");
            List<DataUpdaterV1.OldMenuItem> items = (List<DataUpdaterV1.OldMenuItem>)values.get("items");
            return new DataUpdaterV1.OldCustomKit(cardSlot, slot, name, items);
        }
    }

    @SerializableAs("Bingo.ItemTask")
    public static record OldItemTask(int count, Material item) implements ConfigurationSerializable {
        @NotNull
        @Override
        public Map<String, Object> serialize() {
            return Map.of();
        }

        public static DataUpdaterV1.OldItemTask deserialize(Map<String, Object> values) {
            Material stack = Material.valueOf((String)values.get("item"));
            int count = (Integer)values.get("count");
            return new DataUpdaterV1.OldItemTask(count, stack);
        }
    }

    @SerializableAs("Bingo.MenuItem")
    public static record OldMenuItem(int slot, ItemStack stack) implements ConfigurationSerializable {
        @NotNull
        @Override
        public Map<String, Object> serialize() {
            return Map.of();
        }

        public static DataUpdaterV1.OldMenuItem deserialize(Map<String, Object> values) {
            ItemStack stack = (ItemStack)values.get("stack");
            int slot = (Integer)values.get("slot");
            return new DataUpdaterV1.OldMenuItem(slot, stack);
        }
    }

    @SerializableAs("Player")
    public static record OldPlayer(
        String pluginVersion,
        UUID playerId,
        Location location,
        double health,
        int hunger,
        GameMode mode,
        Location spawn,
        int xpLevel,
        float xpPoints,
        ItemStack[] inventory,
        ItemStack[] enderInventory
    ) implements ConfigurationSerializable {
        @NotNull
        @Override
        public Map<String, Object> serialize() {
            return Map.of();
        }

        public static DataUpdaterV1.OldPlayer deserialize(Map<String, Object> data) {
            return new DataUpdaterV1.OldPlayer(
                (String)data.getOrDefault("version", "-"),
                UUID.fromString((String)data.getOrDefault("uuid", "")),
                (Location)data.getOrDefault("location", new Location(Bukkit.getWorld("world"), 0.0, 0.0, 0.0)),
                (Double)data.getOrDefault("health", 0.0),
                (Integer)data.getOrDefault("hunger", 0),
                GameMode.valueOf((String)data.getOrDefault("gamemode", "SURVIVAL")),
                (Location)data.getOrDefault("spawn_point", new Location(Bukkit.getWorld("world"), 0.0, 0.0, 0.0)),
                (Integer)data.getOrDefault("xp_level", 0),
                ((Double)data.getOrDefault("xp_points", 0.0F)).floatValue(),
                ((ArrayList<ItemStack>)data.getOrDefault("inventory", null)).toArray(new ItemStack[0]),
                ((ArrayList<ItemStack>)data.getOrDefault("ender_inventory", null)).toArray(new ItemStack[0])
            );
        }
    }

    @SerializableAs("Bingo.Statistic")
    public static record OldStatistic(Statistic stat, EntityType entity, Material material) implements ConfigurationSerializable {
        @NotNull
        @Override
        public Map<String, Object> serialize() {
            return Map.of();
        }

        public static DataUpdaterV1.OldStatistic deserialize(Map<String, Object> values) {
            Statistic stat = Statistic.valueOf((String)values.get("statistic"));
            String matString = (String)values.getOrDefault("item", null);
            String entityString = (String)values.getOrDefault("entity", null);
            Material material = matString != null && !matString.isEmpty() ? Material.valueOf(matString) : null;
            EntityType entity = entityString != null && !entityString.isEmpty() ? EntityType.valueOf(entityString) : null;
            return new DataUpdaterV1.OldStatistic(stat, entity, material);
        }
    }

    @SerializableAs("Bingo.StatisticTask")
    public static record OldStatisticTask(int count, DataUpdaterV1.OldStatistic statistic) implements ConfigurationSerializable {
        @NotNull
        @Override
        public Map<String, Object> serialize() {
            return Map.of();
        }

        public static DataUpdaterV1.OldStatisticTask deserialize(Map<String, Object> values) {
            int count = (Integer)values.get("count");
            DataUpdaterV1.OldStatistic statistic = (DataUpdaterV1.OldStatistic)values.get("statistic");
            return new DataUpdaterV1.OldStatisticTask(count, statistic);
        }
    }

    @SerializableAs("TeamTemplate")
    public static record OldTeamTemplate(String name, String hexColor) implements ConfigurationSerializable {
        @NotNull
        @Override
        public Map<String, Object> serialize() {
            return Map.of();
        }

        public static DataUpdaterV1.OldTeamTemplate deserialize(Map<String, Object> data) {
            return new DataUpdaterV1.OldTeamTemplate((String)data.get("name"), (String)data.get("color"));
        }
    }
}
