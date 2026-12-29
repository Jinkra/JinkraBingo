package io.github.steaf23.bingoreloaded.slatt;

import net.kyori.adventure.text.Component;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.gameloop.phase.PregameLobby;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.BingoPlayer;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/** 直播成员管理，点头像切换身份。 */
public class SlattBroadcasterMenu extends SlattMemberMenu {
    @Nullable
    private final BingoSession session;

    public SlattBroadcasterMenu(MenuBoard menuBoard, @Nullable BingoSession session) {
        super(menuBoard, "直播成员");
        this.session = session;
    }

    @Override
    protected List<UUID> members() {
        return SlattBroadcasters.all();
    }

    @Override
    protected Component[] about() {
        return new Component[]{
            SlattUi.text("不参赛，只旁观", SlattUi.MUTED),
            SlattUi.text("拿指南针右键，或输入 /bingo console 打开控制台", SlattUi.MUTED)
        };
    }

    @Override
    protected void toggle(UUID id, @Nullable Player target, Player admin) {
        if (target != null) {
            this.toggle(target, admin);
        } else {
            SlattBroadcasters.remove(id);
            admin.sendMessage(SlattUi.text(name(id) + " 已移出直播成员组。", SlattUi.MUTED));
        }
    }

    void toggle(Player target, Player admin) {
        UUID id = target.getUniqueId();
        BingoSession targetSession = this.session != null && this.session.hasPlayer(target) ? this.session : null;
        if (SlattBroadcasters.isBroadcaster(id)) {
            SlattBroadcasters.remove(id);
            SlattBroadcasterConsole.revokeItem(target);
            if (!SlattBroadcasters.canBroadcast(target)) {
                this.getMenuBoard().closeAll(target);
            }

            target.sendMessage(SlattUi.text("你已离开直播成员组。", SlattUi.MUTED));
            if (!admin.equals(target)) {
                admin.sendMessage(SlattUi.text(target.getName() + " 已移出直播成员组。", SlattUi.MUTED));
            }

            // 开局前移出的，恢复成普通玩家参赛
            if (targetSession != null && targetSession.phase() instanceof PregameLobby lobby) {
                target.setGameMode(Bukkit.getDefaultGameMode());
                targetSession.teamManager.addMemberToTeam(new BingoPlayer(target, targetSession), "auto");
                lobby.initializePlayer(target);
            }

            return;
        }

        SlattBroadcasters.add(id);
        if (targetSession != null) {
            BingoParticipant participant = targetSession.teamManager.getPlayerAsParticipant(target);
            if (participant != null) {
                targetSession.withdraw(participant);
                target.getInventory().clear();
            }

            target.setGameMode(GameMode.SPECTATOR);
        }

        SlattBroadcasterConsole.giveItem(target);
        target.sendMessage(SlattUi.bold("你已加入直播成员组。", SlattUi.GOLD));
        SlattBroadcasterConsole.sendOpenHint(target);
        if (!admin.equals(target)) {
            admin.sendMessage(SlattUi.text(target.getName() + " 已加入直播成员组。", SlattUi.GOLD));
        }
    }
}
