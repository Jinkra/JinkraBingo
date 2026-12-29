package io.github.steaf23.playerdisplay.scoreboard;

import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams.CollisionRule;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams.NameTagVisibility;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams.OptionData;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams.ScoreBoardTeamInfo;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams.TeamMode;
import io.github.steaf23.playerdisplay.PlayerDisplay;
import java.util.Collection;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

public class TeamPacketHelper {
    public static void createTeamVisibleToPlayer(
        Player player, String identifier, Component displayName, Component prefix, Component suffix, Collection<String> entries
    ) {
        ScoreBoardTeamInfo info = new ScoreBoardTeamInfo(displayName, prefix, suffix, NameTagVisibility.ALWAYS, CollisionRule.ALWAYS, null, OptionData.NONE);
        PacketWrapper<WrapperPlayServerTeams> packet = new WrapperPlayServerTeams(identifier, TeamMode.CREATE, info, entries);
        PlayerDisplay.sendPlayerPacket(player, packet);
    }

    public static void removeTeamVisibleToPlayer(Player player, String identifier) {
        PacketWrapper<WrapperPlayServerTeams> packet = new WrapperPlayServerTeams(identifier, TeamMode.REMOVE, (ScoreBoardTeamInfo)null);
        PlayerDisplay.sendPlayerPacket(player, packet);
    }
}
