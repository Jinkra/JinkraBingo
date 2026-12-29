package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.gameloop.phase.BingoGame;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import java.util.Comparator;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** 中途加入：上面选队伍，下面点还没参赛的玩家。 */
public class SlattLateJoinMenu extends SlattMenu {
    private static final int FIRST_HEAD = 18;
    private static final int HEADS = 27;
    private final BingoSession session;
    private String teamId;

    public SlattLateJoinMenu(MenuBoard board, BingoSession session) {
        super(board, "中途加入", 6);
        this.session = session;
    }

    @Override
    protected void draw() {
        this.backButton(49);
        BingoGame game = SlattStandings.game(this.session);
        if (game == null) {
            this.addItem(SlattUi.button(22, Material.CLOCK, "现在没有对局", SlattUi.text("等待区里直接选队就行", SlattUi.MUTED)));
            return;
        }

        int max = this.session.teamManager.getMaxTeamSize();
        List<BingoTeam> teams = this.session
            .teamManager
            .getActiveTeams()
            .getTeams()
            .stream()
            .sorted(Comparator.<BingoTeam>comparingInt(t -> SlattTeams.indexOf(t.getIdentifier())).thenComparing(BingoTeam::getIdentifier))
            .limit(7L)
            .toList();
        BingoTeam chosen = teams.stream()
            .filter(t -> t.getIdentifier().equals(this.teamId))
            .findFirst()
            .orElse(teams.stream().filter(t -> !t.outOfTheGame).min(Comparator.comparingInt(t -> t.getMembers().size())).orElse(null));

        for (int i = 0; i < teams.size(); i++) {
            BingoTeam team = teams.get(i);
            boolean on = team == chosen;
            this.addAction(
                new ItemTemplate(
                        1 + i,
                        SlattUi.dyed(team.getColor(), "BANNER"),
                        SlattUi.teamName(team),
                        SlattUi.field("人数", team.getMembers().size() + "/" + max),
                        on ? SlattUi.text("✔ 加到这队", SlattUi.GOOD) : SlattUi.hint("点击选这队")
                    )
                    .setGlowing(on),
                args -> {
                    this.teamId = team.getIdentifier();
                    this.refresh();
                }
            );
        }

        List<Player> waiting = Bukkit.getOnlinePlayers()
            .stream()
            .map(p -> (Player)p)
            .filter(p -> this.session.hasPlayer(p) && this.session.teamManager.getPlayerAsParticipant(p) == null && !SlattBroadcasters.isBroadcaster(p.getUniqueId()))
            .sorted(Comparator.comparing(Player::getName))
            .limit(HEADS)
            .toList();
        if (waiting.isEmpty()) {
            this.addItem(SlattUi.button(31, Material.CLOCK, "没有人在等", SlattUi.text("旁观的玩家会显示在这里", SlattUi.MUTED), SlattUi.text("直播成员要先移出直播组", SlattUi.MUTED)));
        }

        for (int i = 0; i < waiting.size(); i++) {
            Player player = waiting.get(i);
            this.addAction(
                SlattUi.head(FIRST_HEAD + i, player, SlattUi.bold(player.getName(), SlattUi.TEXT), SlattUi.hint(chosen == null ? "没有能加的队伍" : "点击加入选中的队伍")),
                args -> {
                    if (chosen != null && player.isOnline() && !game.joinLate(player, chosen)) {
                        args.player().sendMessage(SlattUi.text("没有加成，这队可能满员或已被淘汰。", SlattUi.BAD));
                    }

                    this.refresh();
                }
            );
        }
    }
}
