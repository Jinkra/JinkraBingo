package io.github.steaf23.bingoreloaded.tasks;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Statistic;
import org.bukkit.Statistic.Type;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.NotNull;

public record BingoStatistic(@NotNull Statistic stat, @Nullable EntityType entityType, @Nullable Material materialType) {
    private static final Set<EntityType> validEntityTypes = getValidEntityTypes();

    public BingoStatistic(Statistic stat) {
        this(stat, null, null);
    }

    public BingoStatistic(Statistic stat, @Nullable EntityType entityType) {
        this(stat, entityType, null);
    }

    public BingoStatistic(Statistic stat, @Nullable Material materialType) {
        this(stat, null, materialType);
    }

    private static BingoStatistic createStatistic(@Nullable String statistic, @Nullable String entityStr, @Nullable String materialStr) {
        Statistic stat = Statistic.valueOf(statistic);
        EntityType entity = null;
        if (entityStr != null && !entityStr.isEmpty()) {
            entity = EntityType.valueOf(entityStr);
        }

        Material material = null;
        if (materialStr != null && !materialStr.isEmpty()) {
            material = Material.valueOf(materialStr);
        }

        return new BingoStatistic(stat, entity, material);
    }

    @Nullable
    private static EntityType getEntityFromString(@Nullable String type) {
        return type != null && !type.isEmpty()
            ? RegistryAccess.registryAccess().getRegistry(RegistryKey.ENTITY_TYPE).get(new NamespacedKey("minecraft", type))
            : null;
    }

    @Nullable
    private static Material getMaterialFromString(@Nullable String type) {
        return type != null && !type.isEmpty() ? Material.valueOf(type) : null;
    }

    public static List<Statistic> getStatisticsOfCategory(BingoStatistic.StatisticCategory category) {
        List<Statistic> result = new ArrayList<>();

        for (Statistic stat : Statistic.values()) {
            if (determineStatCategory(stat) == category) {
                result.add(stat);
            }
        }

        return result;
    }

    private static Set<EntityType> getValidEntityTypes() {
        Set<EntityType> types = new HashSet<>();
        Arrays.stream(Material.values()).forEach(mat -> {
            if (mat.name().contains("_SPAWN_EGG")) {
                types.add(EntityType.valueOf(mat.name().replace("_SPAWN_EGG", "")));
            }
        });
        return types;
    }

    public static boolean isEntityValidForStatistic(EntityType type) {
        return validEntityTypes.contains(type);
    }

    public boolean getsUpdatedWithIncrementEvent() {
        if (this.getCategory() == BingoStatistic.StatisticCategory.TRAVEL) {
            return false;
        } else {
            return switch (this.stat) {
                case PLAY_ONE_MINUTE, SNEAK_TIME, TOTAL_WORLD_TIME, TIME_SINCE_REST, TIME_SINCE_DEATH -> false;
                default -> true;
            };
        }
    }

    public static BingoStatistic.StatisticCategory determineStatCategory(Statistic stat) {
        return switch (stat) {
            case PLAY_ONE_MINUTE, SNEAK_TIME, TOTAL_WORLD_TIME, TIME_SINCE_REST, TIME_SINCE_DEATH, TALKED_TO_VILLAGER, TRADED_WITH_VILLAGER, DEATHS, MOB_KILLS, PLAYER_KILLS, FISH_CAUGHT, ANIMALS_BRED, LEAVE_GAME, JUMP, DROP_COUNT, RAID_TRIGGER, ARMOR_CLEANED, BANNER_CLEANED, ITEM_ENCHANTED, RAID_WIN, TARGET_HIT, CLEAN_SHULKER_BOX -> BingoStatistic.StatisticCategory.OTHER;
            case DROP, PICKUP, USE_ITEM, BREAK_ITEM, CRAFT_ITEM, KILL_ENTITY, ENTITY_KILLED_BY, MINE_BLOCK -> BingoStatistic.StatisticCategory.ROOT_STATISTIC;
            case DAMAGE_DEALT, DAMAGE_TAKEN, DAMAGE_DEALT_ABSORBED, DAMAGE_DEALT_RESISTED, DAMAGE_RESISTED, DAMAGE_ABSORBED, DAMAGE_BLOCKED_BY_SHIELD -> BingoStatistic.StatisticCategory.DAMAGE;
            case CAKE_SLICES_EATEN, CAULDRON_FILLED, BREWINGSTAND_INTERACTION, BEACON_INTERACTION, NOTEBLOCK_PLAYED, CAULDRON_USED, NOTEBLOCK_TUNED, FLOWER_POTTED, RECORD_PLAYED, FURNACE_INTERACTION, CRAFTING_TABLE_INTERACTION, SLEEP_IN_BED, INTERACT_WITH_BLAST_FURNACE, INTERACT_WITH_SMOKER, INTERACT_WITH_LECTERN, INTERACT_WITH_CAMPFIRE, INTERACT_WITH_CARTOGRAPHY_TABLE, INTERACT_WITH_LOOM, INTERACT_WITH_STONECUTTER, BELL_RING, INTERACT_WITH_ANVIL, INTERACT_WITH_GRINDSTONE, INTERACT_WITH_SMITHING_TABLE -> BingoStatistic.StatisticCategory.BLOCK_INTERACT;
            case OPEN_BARREL, CHEST_OPENED, ENDERCHEST_OPENED, SHULKER_BOX_OPENED, TRAPPED_CHEST_TRIGGERED, HOPPER_INSPECTED, DROPPER_INSPECTED, DISPENSER_INSPECTED -> BingoStatistic.StatisticCategory.CONTAINER_INTERACT;
            case STRIDER_ONE_CM, MINECART_ONE_CM, CLIMB_ONE_CM, FLY_ONE_CM, WALK_UNDER_WATER_ONE_CM, BOAT_ONE_CM, PIG_ONE_CM, HORSE_ONE_CM, CROUCH_ONE_CM, AVIATE_ONE_CM, WALK_ONE_CM, WALK_ON_WATER_ONE_CM, SWIM_ONE_CM, FALL_ONE_CM, SPRINT_ONE_CM -> BingoStatistic.StatisticCategory.TRAVEL;
        };
    }

    public static String createDescription(Statistic stat) {
        switch (stat) {
            default:
                return "";
        }
    }

    public static Material getMaterial(BingoStatistic statistic) {
        return switch (statistic.stat) {
            case PLAY_ONE_MINUTE -> Material.CLOCK;
            case SNEAK_TIME -> Material.SCULK_SHRIEKER;
            case TOTAL_WORLD_TIME -> Material.FILLED_MAP;
            case TIME_SINCE_REST -> Material.YELLOW_BED;
            case TIME_SINCE_DEATH -> Material.RECOVERY_COMPASS;
            case DROP, PICKUP, USE_ITEM, BREAK_ITEM, CRAFT_ITEM, KILL_ENTITY, ENTITY_KILLED_BY, MINE_BLOCK -> rootStatMaterial(statistic);
            case DAMAGE_DEALT -> Material.DIAMOND_SWORD;
            case DAMAGE_TAKEN -> Material.IRON_CHESTPLATE;
            case DAMAGE_DEALT_ABSORBED -> Material.DAMAGED_ANVIL;
            case DAMAGE_DEALT_RESISTED -> Material.NETHERITE_SWORD;
            case DAMAGE_RESISTED -> Material.DIAMOND_CHESTPLATE;
            case DAMAGE_ABSORBED -> Material.SPONGE;
            case DAMAGE_BLOCKED_BY_SHIELD -> Material.SHIELD;
            case TALKED_TO_VILLAGER -> Material.POPPY;
            case TRADED_WITH_VILLAGER -> Material.EMERALD;
            case DEATHS -> Material.SKELETON_SKULL;
            case MOB_KILLS -> Material.CREEPER_HEAD;
            case PLAYER_KILLS -> Material.PLAYER_HEAD;
            case FISH_CAUGHT -> Material.TROPICAL_FISH;
            case ANIMALS_BRED -> Material.WHEAT;
            case LEAVE_GAME -> Material.BARRIER;
            case JUMP -> Material.RABBIT_FOOT;
            case DROP_COUNT, HOPPER_INSPECTED -> Material.HOPPER;
            case RAID_TRIGGER -> Material.CROSSBOW;
            case ARMOR_CLEANED -> Material.LEATHER_CHESTPLATE;
            case BANNER_CLEANED -> Material.WHITE_BANNER;
            case ITEM_ENCHANTED -> Material.ENCHANTING_TABLE;
            case RAID_WIN -> Material.TOTEM_OF_UNDYING;
            case TARGET_HIT -> Material.TARGET;
            case CLEAN_SHULKER_BOX -> Material.SHULKER_SHELL;
            case CAKE_SLICES_EATEN -> Material.CAKE;
            case CAULDRON_FILLED -> Material.CAULDRON;
            case BREWINGSTAND_INTERACTION -> Material.BREWING_STAND;
            case BEACON_INTERACTION -> Material.BEACON;
            case NOTEBLOCK_PLAYED, NOTEBLOCK_TUNED -> Material.NOTE_BLOCK;
            case CAULDRON_USED -> Material.WATER_BUCKET;
            case FLOWER_POTTED -> Material.FLOWER_POT;
            case RECORD_PLAYED -> Material.MUSIC_DISC_CAT;
            case FURNACE_INTERACTION -> Material.FURNACE;
            case CRAFTING_TABLE_INTERACTION -> Material.CRAFTING_TABLE;
            case SLEEP_IN_BED -> Material.RED_BED;
            case INTERACT_WITH_BLAST_FURNACE -> Material.BLAST_FURNACE;
            case INTERACT_WITH_SMOKER -> Material.SMOKER;
            case INTERACT_WITH_LECTERN -> Material.LECTERN;
            case INTERACT_WITH_CAMPFIRE -> Material.CAMPFIRE;
            case INTERACT_WITH_CARTOGRAPHY_TABLE -> Material.CARTOGRAPHY_TABLE;
            case INTERACT_WITH_LOOM -> Material.LOOM;
            case INTERACT_WITH_STONECUTTER -> Material.STONECUTTER;
            case BELL_RING -> Material.BELL;
            case INTERACT_WITH_ANVIL -> Material.ANVIL;
            case INTERACT_WITH_GRINDSTONE -> Material.GRINDSTONE;
            case INTERACT_WITH_SMITHING_TABLE -> Material.SMITHING_TABLE;
            case OPEN_BARREL -> Material.BARREL;
            case CHEST_OPENED -> Material.CHEST;
            case ENDERCHEST_OPENED -> Material.ENDER_CHEST;
            case SHULKER_BOX_OPENED -> Material.SHULKER_BOX;
            case TRAPPED_CHEST_TRIGGERED -> Material.TRAPPED_CHEST;
            case DROPPER_INSPECTED -> Material.DROPPER;
            case DISPENSER_INSPECTED -> Material.DISPENSER;
            case STRIDER_ONE_CM -> Material.WARPED_FUNGUS_ON_A_STICK;
            case MINECART_ONE_CM -> Material.MINECART;
            case CLIMB_ONE_CM -> Material.EMERALD_ORE;
            case FLY_ONE_CM -> Material.COMMAND_BLOCK;
            case WALK_UNDER_WATER_ONE_CM -> Material.GOLDEN_BOOTS;
            case BOAT_ONE_CM -> Material.OAK_BOAT;
            case PIG_ONE_CM -> Material.CARROT_ON_A_STICK;
            case HORSE_ONE_CM -> Material.SADDLE;
            case CROUCH_ONE_CM -> Material.SCULK_SENSOR;
            case AVIATE_ONE_CM -> Material.ELYTRA;
            case WALK_ONE_CM -> Material.LEATHER_BOOTS;
            case WALK_ON_WATER_ONE_CM -> Material.ICE;
            case SWIM_ONE_CM -> Material.BUBBLE_CORAL;
            case FALL_ONE_CM -> Material.LAVA_BUCKET;
            case SPRINT_ONE_CM -> Material.FEATHER;
        };
    }

    public BingoStatistic.StatisticCategory getCategory() {
        return determineStatCategory(this.stat);
    }

    private static Material rootStatMaterial(BingoStatistic statistic) {
        if (statistic.materialType == null || statistic.stat.getType() != Type.ITEM && statistic.stat.getType() != Type.BLOCK) {
            return statistic.entityType != null && statistic.stat.getType() == Type.ENTITY
                ? Material.valueOf(statistic.entityType.name() + "_SPAWN_EGG")
                : Material.GLOBE_BANNER_PATTERN;
        } else {
            return statistic.materialType;
        }
    }

    public boolean hasMaterialComponent() {
        return this.materialType != null;
    }

    public boolean hasEntityComponent() {
        return this.entityType != null;
    }

    public static enum StatisticCategory {
        TRAVEL,
        BLOCK_INTERACT,
        CONTAINER_INTERACT,
        DAMAGE,
        ROOT_STATISTIC,
        OTHER;
    }
}
