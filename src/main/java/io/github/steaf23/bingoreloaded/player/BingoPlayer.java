package io.github.steaf23.bingoreloaded.player;

import io.github.steaf23.bingoreloaded.gui.map.BingoCardMapRenderer;
import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.cards.TaskCard;
import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.data.BingoStatType;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.gameloop.phase.BingoGame;
import io.github.steaf23.bingoreloaded.gui.inventory.EffectOptionFlags;
import io.github.steaf23.bingoreloaded.gui.inventory.item.SerializableItem;
import io.github.steaf23.bingoreloaded.item.ItemCooldownManager;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.settings.PlayerKit;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import io.github.steaf23.playerdisplay.util.PDCHelper;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapRenderer;
import org.bukkit.map.MapView;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class BingoPlayer implements BingoParticipant {
    private BingoTeam team;
    public final String playerName;
    private final BingoSession session;
    private final UUID playerId;
    private final Component displayName;
    private final ItemCooldownManager itemCooldowns;
    private final int POTION_DURATION = 1728000;

    public BingoPlayer(Player player, BingoSession session) {
        this.playerId = player.getUniqueId();
        this.session = session;
        this.playerName = player.getName();
        this.displayName = player.displayName();
        this.itemCooldowns = new ItemCooldownManager();
        this.team = null;
    }

    @Override
    public Optional<Player> sessionPlayer() {
        if (!this.offline().isOnline()) {
            return Optional.empty();
        } else {
            Player player = Bukkit.getPlayer(this.playerId);
            return player != null && this.session.hasPlayer(player) ? Optional.of(player) : Optional.empty();
        }
    }

    @Override
    public String getName() {
        return this.playerName;
    }

    @Override
    public UUID getId() {
        return this.playerId;
    }

    @Override
    public Component getDisplayName() {
        return this.displayName;
    }

    public OfflinePlayer offline() {
        return Bukkit.getOfflinePlayer(this.playerId);
    }

    @Override
    public void giveKit(PlayerKit kit) {
        if (!this.sessionPlayer().isEmpty()) {
            Player player = this.sessionPlayer().get();
            List<SerializableItem> items = kit.getItems(this.getTeam().getColor());
            player.closeInventory();
            Inventory inv = player.getInventory();
            inv.clear();
            items.forEach(i -> {
                ItemMeta meta = i.stack().getItemMeta();
                if (!PlayerKit.WAND_ITEM.isCompareKeyEqual(i.stack())) {
                    meta.removeItemFlags(ItemFlag.values());
                }

                PersistentDataContainer pdc = meta.getPersistentDataContainer();
                pdc.set(PDCHelper.createKey("kit.kit_item"), PersistentDataType.BOOLEAN, true);
                i.stack().setItemMeta(meta);
                inv.setItem(i.slot(), i.stack());
            });
        }
    }

    @Override
    public void giveBingoCard(int cardSlot, @Nullable MapRenderer mapRenderer) {
        if (!this.sessionPlayer().isEmpty()) {
            Player player = this.sessionPlayer().get();
            ItemTemplate cardItem = mapRenderer == null ? PlayerKit.CARD_ITEM : PlayerKit.CARD_ITEM_RENDERABLE;
            BingoReloaded.scheduleTask(task -> {
                // 副手里的旧卡片也要收回，否则会多出一张
                ItemStack[] contents = player.getInventory().getContents();

                for (int i = 0; i < contents.length; i++) {
                    if (cardItem.isCompareKeyEqual(contents[i])) {
                        player.getInventory().setItem(i, null);
                    }
                }

                if (cardItem.isCompareKeyEqual(player.getItemOnCursor())) {
                    player.setItemOnCursor(null);
                }

                ItemStack existingItem = player.getInventory().getItem(cardSlot);
                ItemStack card;
                if (mapRenderer == null) {
                    card = cardItem.buildItem();
                } else {
                    ItemTemplate map = cardItem.copy().addMetaModifier(meta -> {
                        if (!(meta instanceof MapMeta mapMeta)) {
                            ConsoleMessenger.bug("No valid map item found to render texture to.", this);
                            return meta;
                        } else {
                            mapMeta.setMapView(
                                mapRenderer instanceof BingoCardMapRenderer cardRenderer
                                    ? cardRenderer.sharedView(player.getWorld())
                                    : BingoCardMapRenderer.createView(player.getWorld(), mapRenderer)
                            );
                            return mapMeta;
                        }
                    });
                    card = map.buildItem();
                }

                player.getInventory().setItem(cardSlot, card);
                if (existingItem != null && !existingItem.getType().isAir()) {
                    Map<Integer, ItemStack> leftOver = player.getInventory().addItem(new ItemStack[]{existingItem});

                    for (ItemStack stack : leftOver.values()) {
                        player.getWorld().dropItem(player.getLocation(), stack);
                    }
                }
            });
        }
    }

    @Override
    public void giveEffects(EnumSet<EffectOptionFlags> effects, int gracePeriod) {
        if (!this.sessionPlayer().isEmpty()) {
            this.takeEffects(false);
            Player player = this.sessionPlayer().get();
            BingoReloaded.scheduleTask(task -> {
                if (effects.contains(EffectOptionFlags.NIGHT_VISION)) {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 1728000, 1, false, false));
                }

                if (effects.contains(EffectOptionFlags.WATER_BREATHING)) {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.WATER_BREATHING, 1728000, 1, false, false));
                }

                if (effects.contains(EffectOptionFlags.FIRE_RESISTANCE)) {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 1728000, 1, false, false));
                }

                if (effects.contains(EffectOptionFlags.SPEED)) {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 1728000, 1, false, false));
                }

                player.addPotionEffect(new PotionEffect(PotionEffectType.SATURATION, 2, 100, false, false));
                player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 2, 100, false, false));
                player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 20 * gracePeriod, 100, false, false));
            });
        }
    }

    @Override
    public void takeEffects(boolean force) {
        if (force) {
            Player p = Bukkit.getPlayer(this.playerId);
            if (p != null) {
                p.clearActivePotionEffects();
            }
        } else {
            if (this.sessionPlayer().isEmpty()) {
                return;
            }

            this.sessionPlayer().get().clearActivePotionEffects();
        }
    }

    @Override
    public void showDeathMatchTask(GameTask task) {
        if (!this.sessionPlayer().isEmpty()) {
            String itemKey = task.material.isBlock() ? "block" : "item";
            itemKey = itemKey + ".minecraft." + task.material.getKey().getKey();
            this.sessionPlayer().get().sendMessage(BingoMessage.DEATHMATCH_ITEM.asPhrase(Component.translatable(itemKey)).color(NamedTextColor.GOLD));
        }
    }

    @Override
    public void showCard(GameTask deathMatchTask) {
        BingoTeam playerTeam = this.getTeam();
        if (playerTeam == null) {
            ConsoleMessenger.bug("Invalid team for player " + this.playerName + "!", this);
        } else {
            Optional<TaskCard> card = playerTeam.getCard();
            this.sessionPlayer().ifPresent(player -> {
                if (deathMatchTask != null) {
                    this.showDeathMatchTask(deathMatchTask);
                } else {
                    card.ifPresentOrElse(c -> c.showInventory(player), () -> BingoMessage.NO_PLAYER_CARD.sendToAudience(player));
                }
            });
        }
    }

    @Override
    public boolean alwaysActive() {
        return false;
    }

    public void useGoUpWand(ItemStack wand, double wandCooldownSeconds, int downDistance, int upDistance, int platformLifetimeSeconds) {
        if (!this.sessionPlayer().isEmpty()) {
            Player player = this.sessionPlayer().get();
            if (PlayerKit.WAND_ITEM.isCompareKeyEqual(wand)) {
                if (!this.itemCooldowns.isCooldownOver(wand.getType())) {
                    double timeLeft = (double)this.itemCooldowns.getTimeLeft(wand.getType()) / 1000.0;
                    player.sendMessage(BingoMessage.COOLDOWN.asPhrase(Component.text(String.format("%.2f", timeLeft))).color(NamedTextColor.RED));
                } else {
                    BingoReloaded.scheduleTask(
                        task -> {
                            this.itemCooldowns.addCooldown(wand.getType(), (long)((int)(wandCooldownSeconds * 1000.0)));
                            double distance;
                            double fallDistance;
                            if (this.sessionPlayer().isPresent() && this.sessionPlayer().get().isSneaking()) {
                                distance = (double)(-downDistance);
                                fallDistance = 0.0;
                            } else {
                                distance = (double)upDistance;
                                fallDistance = 2.0;
                            }

                            Location teleportLocation = player.getLocation();
                            Location platformLocation = teleportLocation.clone();
                            teleportLocation.setY(teleportLocation.getY() + distance + fallDistance);
                            platformLocation.setY(platformLocation.getY() + distance);
                            BingoGame.spawnPlatform(platformLocation, 1, true);
                            BingoReloaded.scheduleTask(
                                laterTask -> BingoGame.removePlatform(platformLocation, 1), (long)Math.max(0, platformLifetimeSeconds) * 20L
                            );
                            player.teleport(teleportLocation);
                            player.playSound(player, Sound.ENTITY_SHULKER_TELEPORT, 0.8F, 1.0F);
                            player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 200, 100, false, false));
                            BingoReloaded.incrementPlayerStat(player, BingoStatType.WAND_USES);
                        }
                    );
                }
            }
        }
    }

    @Override
    public BingoSession getSession() {
        return this.session;
    }

    @Nullable
    @Override
    public BingoTeam getTeam() {
        return this.team;
    }

    @Override
    public void setTeam(@Nullable BingoTeam team) {
        this.team = team;
    }

    @Override
    public String toString() {
        return this.playerName;
    }

    @NotNull
    @Override
    public Audience audience() {
        return this.sessionPlayer().isPresent() ? this.sessionPlayer().get() : Audience.empty();
    }
}
