package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/** 直播镜头：传送到选手身边，或进入选手的第一人称。 */
public final class SlattCamera {
    private static final Map<UUID, UUID> LAST = new HashMap<>();

    private SlattCamera() {
    }

    public static void follow(Player viewer, UUID targetId, boolean firstPerson) {
        Player target = Bukkit.getPlayer(targetId);
        if (target == null || target.isDead()) {
            viewer.sendMessage(SlattUi.text("这名选手现在不在线，或正在等待复活。", SlattUi.BAD));
            return;
        }

        if (target.equals(viewer)) {
            viewer.sendMessage(SlattUi.text("不能跟拍自己。", SlattUi.BAD));
            return;
        }

        LAST.put(viewer.getUniqueId(), targetId);
        if (firstPerson) {
            viewer.setGameMode(GameMode.SPECTATOR);
        }

        if (viewer.getGameMode() == GameMode.SPECTATOR) {
            viewer.setSpectatorTarget(null);
        }

        viewer.teleport(target);
        if (firstPerson) {
            // 等客户端加载出选手再附身
            BingoReloaded.scheduleTask(task -> {
                if (viewer.isOnline() && target.isOnline() && viewer.getGameMode() == GameMode.SPECTATOR && viewer.getWorld() == target.getWorld()) {
                    viewer.setSpectatorTarget(target);
                }
            }, 10L);
        }

        viewer.sendActionBar(SlattUi.text(firstPerson ? "第一人称：" : "正在跟拍：", SlattUi.MUTED).append(SlattUi.bold(target.getName(), SlattUi.GOLD)));
    }

    /** 按队伍顺序切到下一名在线选手。 */
    public static void next(Player viewer, BingoSession session, boolean firstPerson) {
        List<Player> players = new ArrayList<>();
        session.teamManager
            .getActiveTeams()
            .getTeams()
            .stream()
            .sorted(Comparator.<BingoTeam>comparingInt(t -> SlattTeams.indexOf(t.getIdentifier())).thenComparing(BingoTeam::getIdentifier))
            .forEach(
                team -> team.getMembers()
                        .stream()
                        .sorted(Comparator.comparing(BingoParticipant::getName))
                        .forEach(member -> member.sessionPlayer().filter(p -> !p.equals(viewer) && !p.isDead()).ifPresent(players::add))
            );
        if (players.isEmpty()) {
            viewer.sendMessage(SlattUi.text("现在没有可以跟拍的选手。", SlattUi.BAD));
            return;
        }

        int last = players.indexOf(last(viewer));
        follow(viewer, players.get((last + 1) % players.size()).getUniqueId(), firstPerson);
    }

    @Nullable
    public static Player last(Player viewer) {
        UUID id = LAST.get(viewer.getUniqueId());
        return id == null ? null : Bukkit.getPlayer(id);
    }
}
