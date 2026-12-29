package io.github.steaf23.bingoreloaded.gameloop.phase;

import io.github.steaf23.bingoreloaded.event.BingoSettingsUpdatedEvent;
import io.github.steaf23.bingoreloaded.event.ParticipantJoinedTeamEvent;
import io.github.steaf23.bingoreloaded.event.ParticipantLeftTeamEvent;
import io.github.steaf23.bingoreloaded.event.PlayerJoinedSessionWorldEvent;
import io.github.steaf23.bingoreloaded.event.PlayerLeftSessionWorldEvent;
import io.github.steaf23.bingoreloaded.gameloop.SessionMember;
import org.bukkit.event.player.PlayerInteractEvent;

public interface GamePhase extends SessionMember {
    void end();

    void handlePlayerJoinedSessionWorld(PlayerJoinedSessionWorldEvent var1);

    void handlePlayerLeftSessionWorld(PlayerLeftSessionWorldEvent var1);

    void handleSettingsUpdated(BingoSettingsUpdatedEvent var1);

    void handlePlayerInteract(PlayerInteractEvent var1);

    default void handleParticipantJoinedTeam(ParticipantJoinedTeamEvent event) {
    }

    default void handleParticipantLeftTeam(ParticipantLeftTeamEvent event) {
    }
}
