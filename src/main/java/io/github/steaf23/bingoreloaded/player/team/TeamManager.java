package io.github.steaf23.bingoreloaded.player.team;

import io.github.steaf23.bingoreloaded.data.TeamData;
import io.github.steaf23.bingoreloaded.event.BingoSettingsUpdatedEvent;
import io.github.steaf23.bingoreloaded.event.PlayerJoinedSessionWorldEvent;
import io.github.steaf23.bingoreloaded.event.PlayerLeftSessionWorldEvent;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import java.util.Map;
import java.util.Set;
import org.bukkit.entity.Player;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

public interface TeamManager {
    void setup();

    void reset();

    default int getParticipantCount() {
        return this.getParticipants().size();
    }

    default Set<BingoParticipant> getParticipants() {
        return this.getActiveTeams().getAllParticipants();
    }

    Map<String, TeamData.TeamTemplate> getJoinableTeams();

    BingoTeamContainer getActiveTeams();

    @Nullable
    default BingoParticipant getPlayerAsParticipant(@NonNull Player player) {
        for (BingoParticipant participant : this.getParticipants()) {
            if (participant.getId().equals(player.getUniqueId())) {
                return participant;
            }
        }

        return null;
    }

    default int getTeamCount() {
        return this.getActiveTeams().teamCount();
    }

    boolean addMemberToTeam(BingoParticipant var1, String var2);

    boolean removeMemberFromTeam(@Nullable BingoParticipant var1);

    int getMaxTeamSize();

    int getTotalParticipantCapacity();

    default void handleSettingsUpdated(BingoSettingsUpdatedEvent event) {
    }

    default void handlePlayerJoinedSessionWorld(PlayerJoinedSessionWorldEvent event) {
    }

    default void handlePlayerLeftSessionWorld(PlayerLeftSessionWorldEvent event) {
    }
}
