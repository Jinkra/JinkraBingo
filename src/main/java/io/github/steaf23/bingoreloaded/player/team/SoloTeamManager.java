package io.github.steaf23.bingoreloaded.player.team;

import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.data.TeamData;
import io.github.steaf23.bingoreloaded.event.ParticipantJoinedTeamEvent;
import io.github.steaf23.bingoreloaded.event.ParticipantLeftTeamEvent;
import io.github.steaf23.bingoreloaded.event.PlayerJoinedSessionWorldEvent;
import io.github.steaf23.bingoreloaded.event.PlayerLeftSessionWorldEvent;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.placeholder.BingoPlaceholderFormatter;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.BingoPlayer;
import io.github.steaf23.bingoreloaded.slatt.SlattBroadcasters;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.util.HashSet;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.util.HSVLike;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.jetbrains.annotations.NotNull;

public class SoloTeamManager implements TeamManager {
    private final BingoTeamContainer teams;
    private final BingoSession session;
    private final BingoTeam autoTeam;

    public SoloTeamManager(BingoSession session) {
        this.session = session;
        this.teams = new BingoTeamContainer();
        TextColor autoTeamColor = TextColor.fromHexString("#fdffa8");
        if (autoTeamColor == null) {
            autoTeamColor = NamedTextColor.WHITE;
        }

        this.autoTeam = new BingoTeam("auto", autoTeamColor, BingoMessage.TEAM_AUTO.asPhrase(), this.createPrefix(autoTeamColor));
        this.teams.addTeam(this.autoTeam);
    }

    private Component createPrefix(TextColor color) {
        String prefixFormat = new BingoPlaceholderFormatter().getTeamFullFormat();
        return BingoMessage.createPhrase(prefixFormat.replace("{0}", "<" + color.toString() + ">").replace("{1}", "✦") + " ");
    }

    private TextColor determineTeamColor() {
        int max = 256;
        int divider = 1;
        int multiplier = 1;
        int amount = this.teams.teamCount() % max + 1;

        for (int i = 0; i < amount; i++) {
            if (divider > 1) {
                multiplier += 2;
            }

            if (i >= divider) {
                divider *= 2;
                multiplier = 1;
            }
        }

        int hue = max / divider * multiplier;
        return TextColor.color(HSVLike.hsvLike((float)hue / 256.0F, 0.7F, 1.0F));
    }

    @Override
    public void setup() {
        this.teams.removeTeam(this.autoTeam);

        for (BingoParticipant participant : new HashSet<>(this.autoTeam.getMembers())) {
            this.autoTeam.removeMember(participant);
            this.setupParticipant(participant);
        }
    }

    @Override
    public void reset() {
        for (BingoTeam team : new HashSet<>(this.teams.getTeams())) {
            for (BingoParticipant member : new HashSet<>(team.getMembers())) {
                this.removeMemberFromTeam(member);
            }

            this.teams.removeTeam(team);
        }

        this.teams.addTeam(this.autoTeam);
    }

    public void setupParticipant(BingoParticipant participant) {
        TextColor teamColor = this.determineTeamColor();
        BingoTeam team = new BingoTeam(participant.getId().toString(), teamColor, participant.getDisplayName(), this.createPrefix(teamColor));
        team.addMember(participant);
        this.teams.addTeam(team);
        BingoMessage.JOIN.sendToAudience(participant, NamedTextColor.GREEN, participant.getTeam().getColoredName());
        ParticipantJoinedTeamEvent joinEvent = new ParticipantJoinedTeamEvent(participant, team, this.session);
        Bukkit.getPluginManager().callEvent(joinEvent);
    }

    @Override
    public Map<String, TeamData.TeamTemplate> getJoinableTeams() {
        return Map.of();
    }

    @Override
    public BingoTeamContainer getActiveTeams() {
        return this.teams;
    }

    @Override
    public boolean addMemberToTeam(BingoParticipant player, String teamId) {
        if (this.session.isRunning()) {
            return false;
        } else {
            this.autoTeam.addMember(player);
            ParticipantJoinedTeamEvent joinEvent = new ParticipantJoinedTeamEvent(player, this.session);
            Bukkit.getPluginManager().callEvent(joinEvent);
            BingoMessage.JOIN_AUTO.sendToAudience(player, NamedTextColor.GREEN);
            return true;
        }
    }

    @Override
    public boolean removeMemberFromTeam(@Nullable BingoParticipant member) {
        if (member == null) {
            return false;
        } else {
            this.removeMemberFromTeamSilently(member);
            ParticipantLeftTeamEvent leaveEvent = new ParticipantLeftTeamEvent(member, this.session);
            Bukkit.getPluginManager().callEvent(leaveEvent);
            BingoMessage.LEAVE.sendToAudience(member, NamedTextColor.RED);
            return true;
        }
    }

    @Override
    public int getMaxTeamSize() {
        return 1;
    }

    @Override
    public int getTotalParticipantCapacity() {
        return Integer.MAX_VALUE;
    }

    @Override
    public void handlePlayerJoinedSessionWorld(PlayerJoinedSessionWorldEvent event) {
        ConsoleMessenger.log(
            event.getPlayer().displayName().append((Component)Component.text(" joined world")).color(NamedTextColor.GOLD),
            this.session.getOverworld().getName()
        );
        BingoParticipant participant = this.getPlayerAsParticipant(event.getPlayer());
        if (participant != null) {
            if (this.session.isRunning()) {
                BingoMessage.JOIN.sendToAudience(participant, NamedTextColor.GREEN, participant.getTeam().getColoredName());
            }
        } else if (SlattBroadcasters.isBroadcaster(event.getPlayer().getUniqueId())) {
            event.getPlayer().setGameMode(GameMode.SPECTATOR);
        } else if (this.session.isRunning()) {
            event.getPlayer().setGameMode(GameMode.SPECTATOR);
            BingoMessage.SPECTATOR_JOIN.sendToAudience(event.getPlayer());
        } else {
            this.addMemberToTeam(new BingoPlayer(event.getPlayer(), this.session), "auto");
        }
    }

    @Override
    public void handlePlayerLeftSessionWorld(PlayerLeftSessionWorldEvent event) {
        ConsoleMessenger.log(
            event.getPlayer().displayName().append((Component)Component.text(" left world")).color(NamedTextColor.GOLD), this.session.getOverworld().getName()
        );
    }

    private void removeMemberFromTeamSilently(@NotNull BingoParticipant member) {
        for (BingoTeam team : this.teams) {
            team.removeMember(member);
        }

        this.teams.removeEmptyTeams("auto");
    }
}
