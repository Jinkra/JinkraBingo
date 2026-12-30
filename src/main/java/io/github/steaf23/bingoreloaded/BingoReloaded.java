package io.github.steaf23.bingoreloaded;

import io.github.steaf23.bingoreloaded.command.AutoBingoCommand;
import io.github.steaf23.bingoreloaded.command.BingoCommand;
import io.github.steaf23.bingoreloaded.command.BingoConfigCommand;
import io.github.steaf23.bingoreloaded.command.BingoTestCommand;
import io.github.steaf23.bingoreloaded.command.TeamChatCommand;
import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.data.BingoStatData;
import io.github.steaf23.bingoreloaded.data.BingoStatType;
import io.github.steaf23.bingoreloaded.data.DataUpdaterV1;
import io.github.steaf23.bingoreloaded.data.TeamData;
import io.github.steaf23.bingoreloaded.data.TexturedMenuData;
import io.github.steaf23.bingoreloaded.data.config.BingoConfigurationData;
import io.github.steaf23.bingoreloaded.data.config.BingoOptions;
import io.github.steaf23.bingoreloaded.data.core.DataAccessor;
import io.github.steaf23.bingoreloaded.data.core.DataStorageSerializerRegistry;
import io.github.steaf23.bingoreloaded.data.core.VirtualDataAccessor;
import io.github.steaf23.bingoreloaded.data.core.configuration.ConfigDataAccessor;
import io.github.steaf23.bingoreloaded.data.core.configuration.YamlDataAccessor;
import io.github.steaf23.bingoreloaded.data.core.helper.SerializablePlayer;
import io.github.steaf23.bingoreloaded.data.core.tag.TagDataAccessor;
import io.github.steaf23.bingoreloaded.data.serializers.BingoSettingsStorageSerializer;
import io.github.steaf23.bingoreloaded.data.serializers.BingoStatisticStorageSerializer;
import io.github.steaf23.bingoreloaded.data.serializers.CustomKitStorageSerializer;
import io.github.steaf23.bingoreloaded.data.serializers.ItemStorageSerializer;
import io.github.steaf23.bingoreloaded.data.serializers.PlayerStorageSerializer;
import io.github.steaf23.bingoreloaded.data.serializers.TaskStorageSerializer;
import io.github.steaf23.bingoreloaded.data.serializers.TeamTemplateStorageSerializer;
import io.github.steaf23.bingoreloaded.gameloop.GameManager;
import io.github.steaf23.bingoreloaded.gameloop.SingularGameManager;
import io.github.steaf23.bingoreloaded.gui.inventory.BingoMenuBoard;
import io.github.steaf23.bingoreloaded.gui.inventory.item.SerializableItem;
import io.github.steaf23.bingoreloaded.gui.map.BingoCardMapRenderer;
import io.github.steaf23.bingoreloaded.placeholder.BingoReloadedPlaceholderExpansion;
import io.github.steaf23.bingoreloaded.settings.BingoSettings;
import io.github.steaf23.bingoreloaded.settings.CustomKit;
import io.github.steaf23.bingoreloaded.slatt.SlattBroadcasters;
import io.github.steaf23.bingoreloaded.slatt.SlattItemListBootstrap;
import io.github.steaf23.bingoreloaded.slatt.SlattLockedItems;
import io.github.steaf23.bingoreloaded.slatt.SlattReferees;
import io.github.steaf23.bingoreloaded.slatt.SlattUi;
import io.github.steaf23.bingoreloaded.tasks.BingoStatistic;
import io.github.steaf23.bingoreloaded.tasks.data.TaskData;
import io.github.steaf23.bingoreloaded.util.bstats.Metrics;
import io.github.steaf23.playerdisplay.PlayerDisplay;
import io.github.steaf23.playerdisplay.inventory.BasicMenu;
import io.github.steaf23.playerdisplay.scoreboard.HUDRegistry;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;

public class BingoReloaded extends JavaPlugin {
    public static final String RESOURCE_PACK_URL = "https://github.com/Steaf23/BingoReloaded/raw/menu-frontend-split-for-resource-pack/resourcepack/BingoReloaded.zip";
    public static final String RESOURCE_PACK_HASH = "6fb0aa69a5c6076eb8d55d964493195588676301";
    public static final ResourcePackInfo RESOURCE_PACK = ResourcePackInfo.resourcePackInfo()
        .uri(URI.create("https://github.com/Steaf23/BingoReloaded/raw/menu-frontend-split-for-resource-pack/resourcepack/BingoReloaded.zip"))
        .hash("6fb0aa69a5c6076eb8d55d964493195588676301")
        .build();
    public static final String CARD_1_21 = "lists_1_21";
    public static final int ONE_SECOND = 20;
    public static boolean PLACEHOLDER_API_ENABLED = false;
    private static BingoReloaded INSTANCE;
    private BingoConfigurationData config;
    private GameManager gameManager;
    private BingoMenuBoard menuBoard;
    private TexturedMenuData textureData;
    private static final Map<String, DataAccessor> accessorMap = new HashMap<>();

    @Override
    public void onLoad() {
        INSTANCE = this;
        PlayerDisplay.setPlugin(this);
    }

    @Override
    public void onEnable() {
        PlayerDisplay.onPluginEnable();
        DataStorageSerializerRegistry.addSerializer(new CustomKitStorageSerializer(), CustomKit.class);
        DataStorageSerializerRegistry.addSerializer(new TaskStorageSerializer(), TaskData.class);
        DataStorageSerializerRegistry.addSerializer(new PlayerStorageSerializer(), SerializablePlayer.class);
        DataStorageSerializerRegistry.addSerializer(new TeamTemplateStorageSerializer(), TeamData.TeamTemplate.class);
        DataStorageSerializerRegistry.addSerializer(new BingoSettingsStorageSerializer(), BingoSettings.class);
        DataStorageSerializerRegistry.addSerializer(new BingoStatisticStorageSerializer(), BingoStatistic.class);
        DataStorageSerializerRegistry.addSerializer(new ItemStorageSerializer(), SerializableItem.class);
        DataUpdaterV1 updater = new DataUpdaterV1(this);
        updater.update();
        this.replaceOldScoreboards();
        addDataAccessor(new YamlDataAccessor(this, "scoreboards"));
        addDataAccessor(new YamlDataAccessor(this, "placeholders"));
        addDataAccessor(new TagDataAccessor(this, "data/cards"));
        addDataAccessor(new TagDataAccessor(this, "data/textures"));
        addDataAccessor(new TagDataAccessor(this, "data/kits"));
        addDataAccessor(new TagDataAccessor(this, "data/" + getDefaultTasksVersion()));
        addDataAccessor(new TagDataAccessor(this, "data/presets"));
        addDataAccessor(new TagDataAccessor(this, "data/player_stats"));
        addDataAccessor(new TagDataAccessor(this, "data/teams"));
        addDataAccessor(new TagDataAccessor(this, "data/players"));
        this.reloadConfig();
        this.saveDefaultConfig();
        PLACEHOLDER_API_ENABLED = Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null;
        if (PLACEHOLDER_API_ENABLED) {
            new BingoReloadedPlaceholderExpansion(this).register();
            ConsoleMessenger.log(Component.text("Enabled Bingo Reloaded Placeholder expansion").color(NamedTextColor.GREEN));
        }

        PlayerDisplay.setItemTranslation(key -> {
            return switch (key) {
                case MENU_PREVIOUS -> BingoMessage.MENU_PREV.asPhrase();
                case MENU_NEXT -> BingoMessage.MENU_NEXT.asPhrase();
                case MENU_ACCEPT -> BingoMessage.MENU_ACCEPT.asPhrase();
                case MENU_SAVE_EXIT -> BingoMessage.MENU_SAVE_EXIT.asPhrase();
                case MENU_FILTER -> BingoMessage.MENU_FILTER.asPhrase();
                case MENU_CLEAR_FILTER -> BingoMessage.MENU_CLEAR_FILTER.asPhrase();
            };
        });
        this.config = new BingoConfigurationData(new ConfigDataAccessor(this));
        if (this.config.getOptionValue(BingoOptions.USE_MAP_RENDERER)) {
            Bukkit.getScheduler().runTaskAsynchronously(this, () -> BingoCardMapRenderer.loadIcons(this));
        }

        PlayerDisplay.enableDebugLogging(this.config.getOptionValue(BingoOptions.ENABLE_DEBUG_LOGGING));
        PlayerDisplay.setUseCustomTextures(this.config.getOptionValue(BingoOptions.USE_INCLUDED_RESOURCE_PACK));
        String language = this.config.getOptionValue(BingoOptions.LANGUAGE);
        SlattItemListBootstrap.renameRegularMode(this);
        BingoMessage.setLanguage(
            addDataAccessor(new YamlDataAccessor(this, language.substring(0, language.length() - 4))),
            addDataAccessor(new YamlDataAccessor(this, "languages/en_us"))
        );
        ConsoleMessenger.log(BingoMessage.CHANGED_LANGUAGE.asPhrase().color(NamedTextColor.GREEN));
        SlattItemListBootstrap.run(this);
        SlattItemListBootstrap.setupTeams();
        SlattBroadcasters.load(this);
        SlattReferees.load(this);
        BasicMenu.pluginTitlePrefix = SlattUi.titlePrefix();
        this.textureData = new TexturedMenuData();
        this.menuBoard = new BingoMenuBoard();
        HUDRegistry hudRegistry = new HUDRegistry();
        if (this.config.getOptionValue(BingoOptions.CONFIGURATION) == BingoOptions.PluginConfiguration.SINGULAR) {
            this.gameManager = new SingularGameManager(this, this.config, this.menuBoard, hudRegistry);
        } else {
            this.gameManager = new GameManager(this, this.config, this.menuBoard, hudRegistry);
        }

        this.gameManager.setup(this.config.getOptionValue(BingoOptions.DEFAULT_WORLDS));
        this.menuBoard.setPlayerOpenPredicate(player -> {
            if (player instanceof Player p && this.gameManager.canPlayerOpenMenus(p)) {
                return true;
            }

            return false;
        });
        TabExecutor autoBingoCommand = new AutoBingoCommand(this.gameManager);
        TabExecutor bingoConfigCommand = new BingoConfigCommand(this.config);
        this.registerCommand("bingo", new BingoCommand(this, this.config, this.gameManager, this.menuBoard));
        this.registerCommand("autobingo", autoBingoCommand);
        this.registerCommand("bingoconfig", bingoConfigCommand);
        this.registerCommand("bingotest", new BingoTestCommand(this, this.menuBoard));
        if (this.config.getOptionValue(BingoOptions.ENABLE_TEAM_CHAT)) {
            TeamChatCommand command = new TeamChatCommand(player -> this.gameManager.getSessionFromWorld(player.getWorld()));
            this.registerCommand("btc", command);
            Bukkit.getPluginManager().registerEvents(command, this);
        }

        Bukkit.getPluginManager().registerEvents(this.menuBoard, this);
        Bukkit.getPluginManager().registerEvents(new SlattLockedItems(), this);
        Bukkit.getPluginManager().registerEvents(hudRegistry, this);
        Metrics bStatsMetrics = new Metrics(this, 22586);
        bStatsMetrics.addCustomChart(
            new Metrics.SimplePie("selected_language", () -> this.config.getOptionValue(BingoOptions.LANGUAGE).replace(".yml", "").replace("languages/", ""))
        );
        bStatsMetrics.addCustomChart(
            new Metrics.SimplePie(
                "plugin_configuration",
                () -> this.config.getOptionValue(BingoOptions.CONFIGURATION) == BingoOptions.PluginConfiguration.SINGULAR ? "Singular" : "Multiple"
            )
        );
        ConsoleMessenger.log(Component.text("Enabled " + this.getName()).color(NamedTextColor.GREEN));
    }

    public void registerCommand(String commandName, TabExecutor executor) {
        PluginCommand command = this.getCommand(commandName);
        if (command != null) {
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        }
    }

    @Override
    public void onDisable() {
        if (this.gameManager != null) {
            this.gameManager.onPluginDisable();
        }

        if (this.menuBoard != null) {
            HandlerList.unregisterAll(this.menuBoard);
            this.menuBoard.shutdown();
        }

        PlayerDisplay.disable();
    }

    public BingoConfigurationData config() {
        return this.config;
    }

    public static void incrementPlayerStat(Player player, BingoStatType stat) {
        boolean savePlayerStatistics = INSTANCE.config.getOptionValue(BingoOptions.SAVE_PLAYER_STATISTICS);
        if (savePlayerStatistics) {
            BingoStatData statsData = new BingoStatData();
            statsData.incrementPlayerStat(player, stat);
        }
    }

    public static void setPlayerStat(Player player, BingoStatType stat, int value) {
        boolean savePlayerStatistics = INSTANCE.config.getOptionValue(BingoOptions.SAVE_PLAYER_STATISTICS);
        if (savePlayerStatistics) {
            BingoStatData statsData = new BingoStatData();
            statsData.setPlayerStat(player.getUniqueId(), stat, value);
        }
    }

    public static int getPlayerStat(Player player, BingoStatType stat) {
        boolean savePlayerStatistics = INSTANCE.config.getOptionValue(BingoOptions.SAVE_PLAYER_STATISTICS);
        if (savePlayerStatistics) {
            BingoStatData statsData = new BingoStatData();
            return statsData.getPlayerStat(player.getUniqueId(), stat);
        } else {
            return 0;
        }
    }

    public static boolean areAdvancementsDisabled() {
        return !Bukkit.advancementIterator().hasNext() || Bukkit.advancementIterator().next() == null;
    }

    public static BingoReloaded getInstance() {
        return INSTANCE;
    }

    public static void scheduleTask(@NotNull Consumer<BukkitTask> task) {
        scheduleTask(task, 0L);
    }

    public static void scheduleTask(@NotNull Consumer<BukkitTask> task, long delay) {
        if (delay <= 0L) {
            Bukkit.getScheduler().runTask(INSTANCE, task);
        } else {
            Bukkit.getScheduler().runTaskLater(INSTANCE, task, delay);
        }
    }

    public static String getDefaultTasksVersion() {
        return "lists_1_21";
    }

    public static void sendResourcePack(Player player) {
        if (PlayerDisplay.useCustomTextures()) {
            player.sendResourcePacks(ResourcePackRequest.resourcePackRequest().packs(RESOURCE_PACK).required(true).build());
        }
    }

    public GameManager getGameManager() {
        return this.gameManager;
    }

    public TexturedMenuData getTextureData() {
        return this.textureData;
    }

    @NotNull
    public static DataAccessor getDataAccessor(@NotNull String location) {
        if (location.isEmpty()) {
            ConsoleMessenger.bug("No location specified for data accessor, returning empty data accessor.", getInstance());
            return new VirtualDataAccessor(location);
        } else if (!accessorMap.containsKey(location)) {
            ConsoleMessenger.bug("No data accessor exists for the specified location (" + location + "), returning empty data accessor.", getInstance());
            return new VirtualDataAccessor(location);
        } else {
            return accessorMap.get(location);
        }
    }

    public static DataAccessor addDataAccessor(DataAccessor accessor) {
        accessorMap.put(accessor.getLocation(), accessor);
        accessor.load();
        return accessor;
    }

    private static final String SCOREBOARD_VERSION = "3.5.0";

    /** 旧版计分板文件用不上新样式，改名留作备份，再写出新的。 */
    private void replaceOldScoreboards() {
        Path file = this.getDataFolder().toPath().resolve("scoreboards.yml");

        try {
            if (Files.exists(file) && !Files.readString(file).contains("version: " + SCOREBOARD_VERSION)) {
                Path backup = file.resolveSibling("scoreboards.old.yml");
                if (Files.exists(backup)) {
                    backup = file.resolveSibling("scoreboards.old-" + System.currentTimeMillis() + ".yml");
                }

                Files.move(file, backup);
                ConsoleMessenger.log("计分板已换成新样式，原文件改名为 " + backup.getFileName());
            }
        } catch (IOException e) {
            ConsoleMessenger.error("SLATT: 更新 scoreboards.yml 失败: " + e.getMessage());
        }
    }

    public void reloadScoreboards() {
        getDataAccessor("scoreboards").load();
    }

    public void reloadPlaceholders() {
        getDataAccessor("placeholders").load();
    }

    public void reloadData() {
        getDataAccessor("data/cards").load();
        getDataAccessor("data/textures").load();
        getDataAccessor("data/kits").load();
        getDataAccessor("data/" + getDefaultTasksVersion()).load();
        getDataAccessor("data/presets").load();
        getDataAccessor("data/player_stats").load();
        getDataAccessor("data/teams").load();
        getDataAccessor("data/players").load();
    }

    public void reloadLanguages() {
        ConsoleMessenger.warn("Reloading languages, however due to how plugins are loaded this may not affect all text");
        ConsoleMessenger.warn("To fully reload the languages restart the server.");
        String selectedLanguage = this.config.getOptionValue(BingoOptions.LANGUAGE);
        String langString = selectedLanguage.substring(0, selectedLanguage.length() - 4);
        getDataAccessor(langString).load();
        if (!selectedLanguage.equals(langString)) {
            getDataAccessor("languages/en_us").load();
        }
    }
}
