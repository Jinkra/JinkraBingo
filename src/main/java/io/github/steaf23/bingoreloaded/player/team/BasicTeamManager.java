package io.github.steaf23.bingoreloaded.player.team;

import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.data.TeamData;
import io.github.steaf23.bingoreloaded.event.BingoSettingsUpdatedEvent;
import io.github.steaf23.bingoreloaded.event.ParticipantJoinedTeamEvent;
import io.github.steaf23.bingoreloaded.event.ParticipantLeftTeamEvent;
import io.github.steaf23.bingoreloaded.event.PlayerJoinedSessionWorldEvent;
import io.github.steaf23.bingoreloaded.event.PlayerLeftSessionWorldEvent;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.placeholder.BingoPlaceholderFormatter;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.BingoPlayer;
import io.github.steaf23.bingoreloaded.slatt.SlattBroadcasters;
import io.github.steaf23.bingoreloaded.slatt.SlattUi;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.checkerframework.checker.nullness.qual.Nullable;

public class BasicTeamManager implements TeamManager {
    private final BingoSession session;
    private final BingoTeamContainer activeTeams;
    private final TeamData teamData;
    private int maxTeamSize;
    private final Map<String, TeamData.TeamTemplate> joinableTeams;
    private final BingoTeam autoTeam;

    public BasicTeamManager(BingoSession session) {
        this.session = session;
        this.teamData = new TeamData();
        this.activeTeams = new BingoTeamContainer();
        this.maxTeamSize = session.settingsBuilder.view().maxTeamSize();
        this.joinableTeams = this.teamData.getTeams();
        ConsoleMessenger.log("Loaded " + this.joinableTeams.size() + " team(s)");
        TextColor autoTeamColor = TextColor.fromHexString("#fdffa8");
        if (autoTeamColor == null) {
            autoTeamColor = NamedTextColor.WHITE;
        }

        this.autoTeam = new BingoTeam("auto", autoTeamColor, BingoMessage.TEAM_AUTO.asPhrase(), this.createAutoPrefix(autoTeamColor));
    }

    private Component createAutoPrefix(TextColor color) {
        String prefixFormat = new BingoPlaceholderFormatter().getTeamFullFormat();
        return BingoMessage.createPhrase(prefixFormat.replace("{0}", "<" + color.toString() + ">").replace("{1}", "✦") + " ");
    }

    private Component createPrefix(TeamData.TeamTemplate template) {
        String prefixFormat = new BingoPlaceholderFormatter().getTeamFullFormat();
        return BingoMessage.createPhrase(prefixFormat.replace("{0}", "<" + template.color().toString() + ">").replace("{1}", template.stringName()) + " ");
    }

    private void addAutoPlayersToTeams() {
        record TeamCount(BingoTeam team, int count) {
        }

        Optional<BingoTeam> automaticTeamOpt = this.activeTeams.getTeams().stream().filter(t -> t.getIdentifier().equals("auto")).findFirst();
        if (!automaticTeamOpt.isEmpty() && !automaticTeamOpt.get().getMembers().isEmpty()) {
            BingoTeam automaticTeam = automaticTeamOpt.get();
            Set<BingoParticipant> automaticTeamPlayers = new HashSet<>(automaticTeam.getMembers());
            int overflowPlayers = this.getTotalParticipantCapacity() - this.activeTeams.getAllParticipants().size();
            if (overflowPlayers < 0) {
                ConsoleMessenger.bug("Can not fit every player into a team", this);
            } else {
                int autoCount = automaticTeamPlayers.size();
                int alreadyActive = (int)this.activeTeams.getTeams().stream().filter(t -> !t.equals(automaticTeam) && !t.getMembers().isEmpty()).count();
                int totalPlayers = alreadyActive + autoCount;
                int desiredTeams = Math.min(4, Math.max(2, totalPlayers));
                desiredTeams = Math.min(desiredTeams, totalPlayers);
                int toActivate = desiredTeams - (int)this.activeTeams.getTeams().stream().filter(t -> !t.equals(automaticTeam)).count();
                int i = 0;

                while (i < toActivate && this.activateAnyTeam() != null) {
                    i++;
                }

                List<TeamCount> counts = new ArrayList<>();

                for (BingoTeam team : this.activeTeams.getTeams()) {
                    if (!team.equals(automaticTeam)) {
                        TeamCount newCount = new TeamCount(team, team.getMembers().size());
                        if (counts.isEmpty()) {
                            counts.add(newCount);
                        } else {
                            int idx = 0;

                            for (TeamCount tCount : counts) {
                                if (newCount.count <= tCount.count) {
                                    counts.add(idx, newCount);
                                    break;
                                }

                                idx++;
                            }

                            if (idx >= counts.size()) {
                                counts.add(newCount);
                            }
                        }
                    }
                }

                Set<BingoParticipant> playersToAssign = new HashSet<>(automaticTeamPlayers);
                for (BingoParticipant participant : playersToAssign) {
                    automaticTeam.removeMember(participant);
                    TeamCount lowest = !counts.isEmpty() ? counts.getFirst() : null;
                    if ((counts.isEmpty() || lowest.count == this.getMaxTeamSize()) && !automaticTeamPlayers.isEmpty()) {
                        BingoTeam newTeam = this.activateAnyTeam();
                        if (newTeam == null) {
                            ConsoleMessenger.bug("Could not fit every player into a team, since there is not enough room!", this);
                            break;
                        }

                        counts.addFirst(new TeamCount(newTeam, 0));
                        lowest = counts.getFirst();
                    }

                    counts.removeFirst();
                    boolean ok = this.addMemberToTeam(participant, lowest.team.getIdentifier());
                    if (ok) {
                        lowest = new TeamCount(lowest.team, lowest.count + 1);
                        automaticTeamPlayers.remove(participant);
                    }

                    int idx = 0;
                    Iterator var17 = counts.iterator();

                    while (true) {
                        if (var17.hasNext()) {
                            TeamCount tCount = (TeamCount)var17.next();
                            if (lowest.count > tCount.count) {
                                idx++;
                                continue;
                            }

                            counts.add(idx, lowest);
                        }

                        if (idx >= counts.size()) {
                            counts.add(lowest);
                        }
                        break;
                    }
                }

                automaticTeamPlayers.clear();
            }
        }
    }

    @Override
    public boolean removeMemberFromTeam(@Nullable BingoParticipant member) {
        boolean success = this.removeMemberFromTeam(member, true);
        if (success && member != null) {
            BingoMessage.LEAVE.sendToAudience(member, NamedTextColor.RED);
        }

        return success;
    }

    public boolean removeMemberFromTeam(@Nullable BingoParticipant player, boolean clearEmptyTeams) {
        if (player == null) {
            return false;
        } else {
            BingoTeam team = player.getTeam();
            if (this.getParticipants().contains(player)) {
                team.removeMember(player);
                if (clearEmptyTeams) {
                    this.activeTeams.removeEmptyTeams("auto");
                }

                ParticipantLeftTeamEvent leaveEvent = new ParticipantLeftTeamEvent(player, team, this.session);
                Bukkit.getPluginManager().callEvent(leaveEvent);
                return true;
            } else {
                return false;
            }
        }
    }

    @Override
    public int getMaxTeamSize() {
        return this.maxTeamSize;
    }

    @Override
    public int getTotalParticipantCapacity() {
        return this.joinableTeams.size() * this.getMaxTeamSize();
    }

    @Override
    public int getTeamCount() {
        return this.activeTeams.teamCount();
    }

    @Override
    public boolean addMemberToTeam(BingoParticipant participant, String teamId) {
        int participantCount = this.getParticipantCount();
        BingoTeam bingoTeam = teamId.equals("auto") ? this.autoTeam : this.activateTeamFromId(teamId);
        if (bingoTeam == null) {
            return false;
        } else if (bingoTeam.hasMember(participant.getId())) {
            return false;
        } else if (bingoTeam.getMembers().size() == this.getMaxTeamSize() && !bingoTeam.equals(this.autoTeam)) {
            return false;
        } else {
            this.removeMemberFromTeam(participant, false);
            if (participantCount == this.getParticipantCount() && participantCount >= this.getTotalParticipantCapacity()) {
                ConsoleMessenger.log(
                    Component.text(
                            "All teams are full! ("
                                + this.getParticipantCount()
                                + "/"
                                + this.getTotalParticipantCapacity()
                                + " players), with a maximum team size of "
                                + this.getMaxTeamSize()
                        )
                        .color(NamedTextColor.RED)
                );
                this.activeTeams.removeEmptyTeams("auto");
                return false;
            } else {
                bingoTeam.addMember(participant);
                this.activeTeams.removeEmptyTeams("auto");
                ParticipantJoinedTeamEvent joinEvent = new ParticipantJoinedTeamEvent(participant, bingoTeam, this.session);
                Bukkit.getPluginManager().callEvent(joinEvent);
                if (teamId.equals("auto")) {
                    BingoMessage.JOIN_AUTO.sendToAudience(participant, NamedTextColor.GREEN);
                } else {
                    BingoMessage.JOIN.sendToAudience(participant, NamedTextColor.GREEN, bingoTeam.getColoredName());
                }

                return true;
            }
        }
    }

    @Override
    public Map<String, TeamData.TeamTemplate> getJoinableTeams() {
        return this.teamData.getTeams();
    }

    @Override
    public BingoTeamContainer getActiveTeams() {
        return this.activeTeams;
    }

    @Nullable
    private BingoTeam activateTeamFromId(String teamId) {
        TeamData.TeamTemplate team = this.joinableTeams.getOrDefault(teamId, null);
        if (team == null) {
            return null;
        } else if (this.session.isRunning() && !this.activeTeams.containsId(teamId)) {
            return null;
        } else {
            Optional<BingoTeam> existingTeam = this.activeTeams.getById(teamId);
            if (existingTeam.isPresent()) {
                return existingTeam.get();
            } else {
                BingoTeam bTeam = new BingoTeam(teamId, team.color(), team.nameComponent(), this.createPrefix(team));
                this.activeTeams.addTeam(bTeam);
                return bTeam;
            }
        }
    }

    @Nullable
    private BingoTeam activateAnyTeam() {
        for (String teamId : this.teamData.getTeams().keySet()) {
            if (!this.activeTeams.containsId(teamId)) {
                return this.activateTeamFromId(teamId);
            }
        }

        return null;
    }

    @Override
    public int getParticipantCount() {
        return this.activeTeams.getAllParticipants().size();
    }

    @Override
    public void setup() {
        this.addAutoPlayersToTeams();
        this.activeTeams.removeTeam(this.autoTeam);
        this.activeTeams.removeEmptyTeams("auto");
    }

    @Override
    public void reset() {
        this.activeTeams.addTeam(this.autoTeam);
    }

    @Override
    public void handleSettingsUpdated(BingoSettingsUpdatedEvent event) {
        int newTeamSize = event.getNewSettings().maxTeamSize();
        if (newTeamSize != this.getMaxTeamSize()) {
            if (this.maxTeamSize < newTeamSize) {
                this.maxTeamSize = newTeamSize;
            } else {
                this.maxTeamSize = newTeamSize;
                if (!this.session.isRunning()) {
                    this.getParticipants().forEach(p -> this.addMemberToTeam(p, "auto"));
                    BingoMessage.TEAM_SIZE_CHANGED.sendToAudience(this.session, NamedTextColor.RED);
                }
            }
        }
    }

    @Override
    public void handlePlayerLeftSessionWorld(PlayerLeftSessionWorldEvent event) {
        ConsoleMessenger.log(
            event.getPlayer().displayName().append((Component)Component.text(" left world")).color(NamedTextColor.GOLD), this.session.getOverworld().getName()
        );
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
            event.getPlayer().sendMessage(SlattUi.text("想参加这一局，可以请裁判让你中途加入。", SlattUi.MUTED));
        } else {
            this.addMemberToTeam(new BingoPlayer(event.getPlayer(), this.session), "auto");
        }
    }
}
