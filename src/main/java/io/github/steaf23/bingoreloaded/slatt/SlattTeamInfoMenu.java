package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** 队伍与跟拍：每队一行，旗帜打开队伍卡片，头像用来跟拍。 */
public class SlattTeamInfoMenu extends SlattMenu {
    private final BingoSession session;

    public SlattTeamInfoMenu(MenuBoard menuBoard, BingoSession session) {
        super(menuBoard, "队伍与跟拍", 6);
        this.session = session;
    }

    @Override
    protected void draw() {
        this.backButton(49);
        List<BingoTeam> teams = SlattStandings.ranked(this.session);
        if (teams.isEmpty()) {
            this.addItem(SlattUi.button(22, Material.CLOCK, "现在没有队伍", SlattUi.text("有人加入后会显示在这里", SlattUi.MUTED)));
            return;
        }

        for (int row = 0; row < Math.min(5, teams.size()); row++) {
            BingoTeam team = teams.get(row);
            boolean hasCard = team.getCard().isPresent();
            ItemTemplate banner = new ItemTemplate(
                0,
                row,
                SlattUi.dyed(team.getColor(), "BANNER"),
                team.getColoredName(),
                SlattUi.field("得分", SlattStandings.scoreText(this.session, team)),
                SlattUi.field("成员", team.getMembers().size() + " 人"),
                hasCard ? SlattUi.hint("点击查看这队的卡片") : SlattUi.none("开局后可以查看卡片")
            );
            this.addAction(banner, args -> team.getCard().ifPresent(card -> card.showInventory((Player)args.player())));
            List<BingoParticipant> members = team.getMembers().stream().sorted(Comparator.comparing(BingoParticipant::getName)).limit(8L).toList();

            for (int i = 0; i < members.size(); i++) {
                this.addMember(row * 9 + 1 + i, team, members.get(i));
            }
        }
    }

    private void addMember(int slot, BingoTeam team, BingoParticipant member) {
        Player online = member.sessionPlayer().orElse(null);
        if (online == null) {
            this.addItem(SlattUi.head(slot, null, member.getId(), member.getName(), SlattUi.text(member.getName(), SlattUi.MUTED), SlattUi.teamName(team), SlattUi.none("不在线")));
            return;
        }

        UUID id = online.getUniqueId();
        Component health = online.isDead() ? SlattUi.text("等待复活", SlattUi.BAD) : SlattUi.text("❤ " + (int)Math.ceil(online.getHealth()), SlattUi.BAD);
        this.addAction(
            SlattUi.head(
                slot,
                online,
                SlattUi.bold(member.getName(), team.getColor()),
                SlattUi.field("血量", health),
                SlattUi.field("位置", SlattUi.place(online.getLocation())),
                SlattUi.field("完成", member.getAmountOfTaskCompleted() + " 项"),
                SlattUi.hint("左键传送过去"),
                SlattUi.hint("右键看第一人称")
            ),
            args -> {
                Player player = (Player)args.player();
                this.getMenuBoard().closeAll(player);
                SlattCamera.follow(player, id, args.clickType().isRightClick());
            }
        );
    }
}
