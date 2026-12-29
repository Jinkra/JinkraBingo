package io.github.steaf23.bingoreloaded.util;

import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableList;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.Lifecycle;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Random;
import net.minecraft.core.Registry;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.RegistryAccess.Frozen;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.NbtException;
import net.minecraft.nbt.ReportedNbtException;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Main;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.WorldLoader.DataLoadContext;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.dedicated.DedicatedServerProperties.WorldDimensionData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.ai.village.VillageSiege;
import net.minecraft.world.entity.npc.CatSpawner;
import net.minecraft.world.entity.npc.WanderingTraderSpawner;
import net.minecraft.world.level.CustomSpawner;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.PatrolSpawner;
import net.minecraft.world.level.levelgen.PhantomSpawner;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.WorldDimensions.Complete;
import net.minecraft.world.level.storage.LevelDataAndDimensions;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelSummary;
import net.minecraft.world.level.storage.PrimaryLevelData;
import net.minecraft.world.level.storage.LevelStorageSource.LevelDirectory;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;
import net.minecraft.world.level.validation.ContentValidationException;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.WorldType;
import org.bukkit.World.Environment;
import org.bukkit.craftbukkit.CraftServer;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.plugin.java.JavaPlugin;

public class CustomWorldCreator {
    public static World createWorld(JavaPlugin plugin, String worldName) {
        String worldFolder = getWorldsFolder(plugin);
        return createBingoWorld(worldFolder + worldName, new NamespacedKey("biome_preset", "small"));
    }

    private static World createBingoWorld(String worldName, NamespacedKey noiseSettingsLocation) {
        CraftServer craftServer = (CraftServer)Bukkit.getServer();
        DedicatedServer console = craftServer.getServer();
        Preconditions.checkState(console.getAllLevels().iterator().hasNext(), "Cannot create additional worlds on STARTUP");
        String name = worldName;
        File folder = new File(Bukkit.getWorldContainer(), name);
        World world = Bukkit.getWorld(name);
        if (world != null) {
            return world;
        } else {
            if (folder.exists()) {
                Preconditions.checkArgument(folder.isDirectory(), "File (%s) exists and isn't a folder", name);
            }

            ResourceKey<LevelStem> actualDimension = LevelStem.OVERWORLD;

            LevelStorageAccess levelStorageAccess;
            try {
                levelStorageAccess = LevelStorageSource.createDefault(Bukkit.getWorldContainer().toPath()).validateAndCreateAccess(name, actualDimension);
            } catch (IOException | ContentValidationException var27) {
                throw new RuntimeException(var27);
            }

            Dynamic<?> dataTag;
            if (levelStorageAccess.hasWorldData()) {
                LevelSummary summary;
                try {
                    dataTag = levelStorageAccess.getDataTag();
                    summary = levelStorageAccess.getSummary(dataTag);
                } catch (NbtException | ReportedNbtException | IOException var26) {
                    LevelDirectory levelDirectory = levelStorageAccess.getLevelDirectory();
                    MinecraftServer.LOGGER.warn("Failed to load world data from {}", levelDirectory.dataFile(), var26);
                    MinecraftServer.LOGGER.info("Attempting to use fallback");

                    try {
                        dataTag = levelStorageAccess.getDataTagFallback();
                        summary = levelStorageAccess.getSummary(dataTag);
                    } catch (NbtException | ReportedNbtException | IOException var25) {
                        MinecraftServer.LOGGER.error("Failed to load world data from {}", levelDirectory.oldDataFile(), var25);
                        MinecraftServer.LOGGER
                            .error(
                                "Failed to load world data from {} and {}. World files may be corrupted. Shutting down.",
                                levelDirectory.dataFile(),
                                levelDirectory.oldDataFile()
                            );
                        return null;
                    }

                    levelStorageAccess.restoreLevelDataFromOld();
                }

                if (summary.requiresManualConversion()) {
                    MinecraftServer.LOGGER.info("This world must be opened in an older version (like 1.6.4) to be safely converted");
                    return null;
                }

                if (!summary.isCompatible()) {
                    MinecraftServer.LOGGER.info("This world was created by an incompatible version.");
                    return null;
                }
            } else {
                dataTag = null;
            }

            DataLoadContext context = console.worldLoader;
            Frozen registryAccess = context.datapackDimensions();
            Registry<LevelStem> contextLevelStemRegistry = registryAccess.lookupOrThrow(Registries.LEVEL_STEM);
            PrimaryLevelData primaryLevelData;
            if (dataTag != null) {
                LevelDataAndDimensions levelDataAndDimensions = LevelStorageSource.getLevelDataAndDimensions(
                    dataTag, context.dataConfiguration(), contextLevelStemRegistry, context.datapackWorldgen()
                );
                primaryLevelData = (PrimaryLevelData)levelDataAndDimensions.worldData();
                registryAccess = levelDataAndDimensions.dimensions().dimensionsRegistryAccess();
            } else {
                WorldOptions worldOptions = new WorldOptions(new Random().nextLong(), true, false);
                WorldDimensionData properties = new WorldDimensionData(GsonHelper.parse("{}"), WorldType.NORMAL.name().toLowerCase(Locale.ROOT));
                LevelSettings levelSettings = new LevelSettings(
                    name,
                    GameType.byId(Bukkit.getDefaultGameMode().getValue()),
                    false,
                    Difficulty.EASY,
                    false,
                    new GameRules(context.dataConfiguration().enabledFeatures()),
                    context.dataConfiguration()
                );
                WorldDimensions worldDimensions = properties.create(context.datapackWorldgen());
                Complete complete = worldDimensions.bake(contextLevelStemRegistry);
                Lifecycle lifecycle = complete.lifecycle().add(context.datapackWorldgen().allRegistriesLifecycle());
                primaryLevelData = new PrimaryLevelData(levelSettings, worldOptions, complete.specialWorldProperty(), lifecycle);
                registryAccess = complete.dimensionsRegistryAccess();
            }

            contextLevelStemRegistry = registryAccess.lookupOrThrow(Registries.LEVEL_STEM);
            LevelStem existingStem = contextLevelStemRegistry.getValue(actualDimension);
            ResourceKey<NoiseGeneratorSettings> noiseSettingsKey = ResourceKey.create(
                Registries.NOISE_SETTINGS, ResourceLocation.fromNamespaceAndPath(noiseSettingsLocation.getNamespace(), noiseSettingsLocation.getKey())
            );
            Registry<NoiseGeneratorSettings> settingsRegistry = console.registryAccess().lookupOrThrow(Registries.NOISE_SETTINGS);
            Optional<Reference<NoiseGeneratorSettings>> bingoNoiseSettings = settingsRegistry.get(noiseSettingsKey);
            LevelStem customStem;
            if (bingoNoiseSettings.isPresent()) {
                ChunkGenerator chunkGen = new NoiseBasedChunkGenerator(existingStem.generator().getBiomeSource(), bingoNoiseSettings.get());
                customStem = new LevelStem(existingStem.type(), chunkGen);
            } else {
                ConsoleMessenger.bug("bingoreloaded datapack is not loaded!", CustomWorldCreator.class);
                customStem = existingStem;
            }

            primaryLevelData.customDimensions = contextLevelStemRegistry;
            primaryLevelData.checkName(name);
            primaryLevelData.setModdedInfo(console.getServerModName(), console.getModdedStatus().shouldReportAsModified());
            if (console.options.has("forceUpgrade")) {
                Main.forceUpgrade(
                    levelStorageAccess,
                    DataFixers.getDataFixer(),
                    console.options.has("eraseCache"),
                    () -> true,
                    registryAccess,
                    console.options.has("recreateRegionFiles")
                );
            }

            long i = BiomeManager.obfuscateSeed(primaryLevelData.worldGenOptions().seed());
            List<CustomSpawner> additionalSpawners = ImmutableList.of(
                new PhantomSpawner(), new PatrolSpawner(), new CatSpawner(), new VillageSiege(), new WanderingTraderSpawner(primaryLevelData)
            );
            String levelName = console.getProperties().levelName;
            ResourceKey<Level> dimensionKey;
            if (name.equals(levelName + "_nether")) {
                dimensionKey = Level.NETHER;
            } else if (name.equals(levelName + "_the_end")) {
                dimensionKey = Level.END;
            } else {
                dimensionKey = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("minecraft", name.toLowerCase(Locale.ROOT)));
            }

            primaryLevelData.getGameRules().getRule(GameRules.RULE_SPAWN_CHUNK_RADIUS).set(0, null);
            ServerLevel serverLevel = new ServerLevel(
                console,
                console.executor,
                levelStorageAccess,
                primaryLevelData,
                dimensionKey,
                customStem,
                console.progressListenerFactory.create(primaryLevelData.getGameRules().getInt(GameRules.RULE_SPAWN_CHUNK_RADIUS)),
                primaryLevelData.isDebugWorld(),
                i,
                additionalSpawners,
                true,
                console.overworld().getRandomSequences(),
                Environment.NORMAL,
                null,
                null
            );
            if (craftServer.getWorld(name) == null) {
                return null;
            } else {
                console.addLevel(serverLevel);
                console.initWorld(serverLevel, primaryLevelData, primaryLevelData, primaryLevelData.worldGenOptions());
                serverLevel.setSpawnSettings(true);
                console.prepareLevels(serverLevel.getChunkSource().chunkMap.progressListener, serverLevel);
                Bukkit.getPluginManager().callEvent(new WorldLoadEvent(serverLevel.getWorld()));
                return serverLevel.getWorld();
            }
        }
    }

    private static String getWorldsFolder(JavaPlugin plugin) {
        return plugin.getDataFolder().getPath().replace("\\", "/") + "/worlds/";
    }
}
