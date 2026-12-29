package io.github.steaf23.bingoreloaded.event.core;

import io.github.steaf23.bingoreloaded.event.BingoDeathmatchTaskCompletedEvent;
import io.github.steaf23.bingoreloaded.event.BingoEndedEvent;
import io.github.steaf23.bingoreloaded.event.BingoPlaySoundEvent;
import io.github.steaf23.bingoreloaded.event.BingoSettingsUpdatedEvent;
import io.github.steaf23.bingoreloaded.event.BingoStatisticCompletedEvent;
import io.github.steaf23.bingoreloaded.event.BingoTaskProgressCompletedEvent;
import io.github.steaf23.bingoreloaded.event.CountdownTimerFinishedEvent;
import io.github.steaf23.bingoreloaded.event.ParticipantJoinedTeamEvent;
import io.github.steaf23.bingoreloaded.event.ParticipantLeftTeamEvent;
import io.github.steaf23.bingoreloaded.event.PlayerJoinedSessionWorldEvent;
import io.github.steaf23.bingoreloaded.event.PlayerLeftSessionWorldEvent;
import io.github.steaf23.bingoreloaded.event.PrepareNextBingoGameEvent;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.gameloop.GameManager;
import io.github.steaf23.bingoreloaded.gameloop.phase.BingoGame;
import io.github.steaf23.bingoreloaded.gameloop.phase.PregameLobby;
import io.github.steaf23.bingoreloaded.slatt.SlattBroadcasterConsole;
import io.github.steaf23.bingoreloaded.slatt.SlattBroadcasters;
import io.github.steaf23.bingoreloaded.slatt.SlattConsoleMenu;
import javax.annotation.Nullable;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerAdvancementDoneEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerStatisticIncrementEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.jetbrains.annotations.NotNull;

public class BingoEventListener implements Listener {
    private final boolean disableAdvancements;
    private final boolean disableStatistics;
    private final GameManager gameManager;

    public BingoEventListener(GameManager gameManager, boolean disableAdvancements, boolean disableStatistics) {
        this.gameManager = gameManager;
        this.disableAdvancements = disableAdvancements;
        this.disableStatistics = disableStatistics;
    }

    @Nullable
    private BingoSession getSession(@NotNull World world) {
        return this.gameManager.getSessionFromWorld(world);
    }

    @EventHandler
    public void handleBingoGameEnded(BingoEndedEvent event) {
        if (event.getSession() != null) {
            event.getSession().handleGameEnded(event);
        }
    }

    @EventHandler
    public void handleTaskProgressCompleted(BingoTaskProgressCompletedEvent event) {
        BingoSession session = event.getSession();
        BingoGame game = session != null && session.isRunning() ? (BingoGame)session.phase() : null;
        if (game != null) {
            game.handleBingoTaskComplete(event);
        }
    }

    @EventHandler
    public void handleDeathmatchTaskCompleted(BingoDeathmatchTaskCompletedEvent event) {
        BingoSession session = event.getSession();
        BingoGame game = session != null && session.isRunning() ? (BingoGame)session.phase() : null;
        if (game != null) {
            game.handleDeathmatchTaskComplete(event);
        }
    }

    @EventHandler
    public void handlePlayerDropItem(PlayerDropItemEvent event) {
        BingoSession session = this.getSession(event.getPlayer().getWorld());
        if (session != null) {
            session.handlePlayerDropItem(event);
            BingoGame game = session.isRunning() ? (BingoGame)session.phase() : null;
            if (game != null && game.isActive()) {
                game.getProgressTracker().handlePlayerDroppedItem(event);
            }
        }
    }

    @EventHandler
    public void handlePlayerInteract(PlayerInteractEvent event) {
        BingoSession session = this.getSession(event.getPlayer().getWorld());
        if (!SlattBroadcasterConsole.ITEM.isCompareKeyEqual(event.getItem())
            || event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            if (session != null) {
                if (event.getHand() == EquipmentSlot.HAND && event.getPlayer().getInventory().getItemInMainHand().equals(event.getItem())
                    || event.getHand() == EquipmentSlot.OFF_HAND && event.getPlayer().getInventory().getItemInOffHand().equals(event.getItem())) {
                    session.phase().handlePlayerInteract(event);
                }
            }
        } else {
            event.setCancelled(true);
            if (SlattBroadcasters.isBroadcaster(event.getPlayer().getUniqueId())) {
                new SlattConsoleMenu(this.gameManager.getMenuBoard(), session).open(event.getPlayer());
            }
        }
    }

    @EventHandler
    public void handleEntityDamage(EntityDamageEvent event) {
        BingoSession session = this.getSession(event.getEntity().getWorld());
        if (session != null) {
            if (session.phase() instanceof PregameLobby
                && event instanceof EntityDamageByEntityEvent damageByEntity
                && damageByEntity.getDamager() instanceof Player) {
                event.setCancelled(true);
                return;
            }

            BingoGame game = session.isRunning() ? (BingoGame)session.phase() : null;
            if (game != null) {
                game.handleEntityDamage(event);
            }
        }
    }

    @EventHandler
    public void handlePlayerDeath(PlayerDeathEvent event) {
        BingoSession session = this.getSession(event.getEntity().getWorld());
        BingoGame game = session != null && session.isRunning() ? (BingoGame)session.phase() : null;
        if (game != null) {
            game.handlePlayerDeath(event);
        }
    }

    @EventHandler
    public void handlePlayerRespawn(PlayerRespawnEvent event) {
        BingoSession session = this.getSession(event.getPlayer().getWorld());
        if (session != null && session.getPhase() instanceof PregameLobby lobby) {
            lobby.handlePlayerRespawn(event);
        } else {
            BingoGame game = session != null && session.isRunning() ? (BingoGame)session.phase() : null;
            if (game != null) {
                game.handlePlayerRespawn(event);
            }
        }
    }

    @EventHandler
    public void handleCountdownFinished(CountdownTimerFinishedEvent event) {
        BingoGame game = event.getSession() != null && event.getSession().isRunning() ? (BingoGame)event.getSession().phase() : null;
        if (game != null) {
            game.handleCountdownFinished(event);
        }
    }

    @EventHandler
    public void handlePlayerAdvancementCompleted(PlayerAdvancementDoneEvent event) {
        if (!this.disableAdvancements) {
            BingoSession session = this.getSession(event.getPlayer().getWorld());
            BingoGame game = session != null && session.isRunning() ? (BingoGame)session.phase() : null;
            if (game != null) {
                game.getProgressTracker().handlePlayerAdvancementDone(event);
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void handlePlayerPickupItem(EntityPickupItemEvent event) {
        BingoSession session = this.getSession(event.getEntity().getWorld());
        BingoGame game = session != null && session.isRunning() ? (BingoGame)session.phase() : null;
        if (game != null && game.isActive()) {
            game.getProgressTracker().handlePlayerPickupItem(event);
        }
    }

    @EventHandler
    public void handleInventoryClicked(InventoryClickEvent event) {
        BingoSession session = this.getSession(event.getWhoClicked().getWorld());
        BingoGame game = session != null && session.isRunning() ? (BingoGame)session.phase() : null;
        if (game != null && game.isActive()) {
            game.getProgressTracker().handleInventoryClicked(event);
        }
    }

    @EventHandler
    public void handlePlayerJoinsServer(PlayerJoinEvent event) {
        this.gameManager.handlePlayerJoinsServer(event);
    }

    @EventHandler
    public void handlePlayerQuitsServer(PlayerQuitEvent event) {
        this.gameManager.handlePlayerQuitsServer(event);
    }

    @EventHandler(
        priority = EventPriority.HIGHEST, ignoreCancelled = true
    )
    public void handlePlayerTeleport(PlayerTeleportEvent event) {
        this.gameManager.handlePlayerTeleport(event);
    }

    @EventHandler
    public void onPlayerItemDamaged(PlayerItemDamageEvent event) {
        BingoSession session = this.getSession(event.getPlayer().getWorld());
        if (session != null && session.isRunning()) {
            ((BingoGame)session.phase()).handlePlayerItemDamaged(event);
        }
    }

    @EventHandler
    public void handleStatisticIncrement(PlayerStatisticIncrementEvent event) {
        if (!this.disableStatistics) {
            BingoSession session = this.getSession(event.getPlayer().getWorld());
            BingoGame game = session != null && session.isRunning() ? (BingoGame)session.phase() : null;
            if (game != null) {
                game.getProgressTracker().handlePlayerStatIncrement(event);
            }
        }
    }

    @EventHandler
    public void handleBingoStatisticCompleted(BingoStatisticCompletedEvent event) {
        if (!this.disableStatistics) {
            BingoSession session = event.getSession();
            BingoGame game = session != null && session.isRunning() ? (BingoGame)session.phase() : null;
            if (game != null) {
                game.getProgressTracker().handleBingoStatisticCompleted(event);
            }
        }
    }

    @EventHandler
    public void handlePlayerMove(PlayerMoveEvent event) {
        BingoSession session = this.getSession(event.getPlayer().getWorld());
        if (session != null) {
            if (session.isRunning()) {
                ((BingoGame)session.phase()).handlePlayerMove(event);
            }
        }
    }

    @EventHandler
    public void handlePlayerPortal(PlayerPortalEvent event) {
        BingoSession session = this.getSession(event.getFrom().getWorld());
        if (session != null) {
            session.handlePlayerPortalEvent(event);
        }
    }

    @EventHandler
    public void handlePlayerBlockBreak(BlockBreakEvent event) {
        BingoSession session = this.getSession(event.getPlayer().getWorld());
        if (session != null) {
            session.handlePlayerBlockBreak(event);
        }
    }

    @EventHandler
    public void handlePlayerBlockPlace(BlockPlaceEvent event) {
        BingoSession session = this.getSession(event.getPlayer().getWorld());
        if (session != null) {
            session.handlePlayerBlockPlace(event);
        }
    }

    @EventHandler
    public void handleSettingsUpdated(BingoSettingsUpdatedEvent event) {
        event.getSession().handleSettingsUpdated(event);
    }

    @EventHandler
    public void handlePlayerJoinedSessionWorld(PlayerJoinedSessionWorldEvent event) {
        event.getSession().handlePlayerJoinedSessionWorld(event);
    }

    @EventHandler
    public void handlePlayerLeftSessionWorld(PlayerLeftSessionWorldEvent event) {
        event.getSession().handlePlayerLeftSessionWorld(event);
    }

    @EventHandler
    public void handleParticipantJoinedTeam(ParticipantJoinedTeamEvent event) {
        event.getSession().handleParticipantJoinedTeam(event);
    }

    @EventHandler
    public void handleParticipantLeftTeam(ParticipantLeftTeamEvent event) {
        event.getSession().handleParticipantLeftTeam(event);
    }

    @EventHandler
    public void handleBingoPlaySoundEvent(BingoPlaySoundEvent event) {
        event.getSession().handlePlaySoundEvent(event);
    }

    @EventHandler
    public void handlePrepareNextBingoGameEvent(PrepareNextBingoGameEvent event) {
        this.gameManager.handlePrepareNextBingoGame(event);
    }
}
