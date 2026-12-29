package io.github.steaf23.bingoreloaded.gui.inventory;

import io.github.steaf23.bingoreloaded.slatt.SlattRules;
import io.github.steaf23.bingoreloaded.data.TeamData;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.BingoPlayer;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.player.team.TeamManager;
import io.github.steaf23.bingoreloaded.slatt.SlattBroadcasters;
import io.github.steaf23.bingoreloaded.slatt.SlattMenu;
import io.github.steaf23.bingoreloaded.slatt.SlattTeams;
import io.github.steaf23.bingoreloaded.slatt.SlattUi;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** 选队：每队一列，上面是旗帜，下面是成员头像。队伍多于 7 支时翻页。 */
public class TeamSelectionMenu extends SlattMenu {
    private static final int MEMBER_ROWS = 4;
    private final BingoSession session;
    private final TeamManager teamManager;
    private int page;

    public TeamSelectionMenu(MenuBoard board, BingoSession session) {
        super(board, "选择队伍", 6);
        this.session = session;
        this.teamManager = session.teamManager;
    }

    /** 对局进行中不能换队，直接提示，不开菜单。 */
    public static void show(MenuBoard board, BingoSession session, Player player) {
        if (session.isRunning()) {
            player.sendMessage(SlattUi.text("对局进行中，等这局结束再选队。", SlattUi.BAD));
        } else if (SlattBroadcasters.isBroadcaster(player.getUniqueId())) {
            player.sendMessage(SlattUi.text("你是直播成员，不能参赛。需要参赛请让管理员移出直播组。", SlattUi.BAD));
        } else {
            new TeamSelectionMenu(board, session).open(player);
        }
    }

    @Override
    protected void draw() {
        if (this.session.isRunning()) {
            this.addItem(SlattUi.button(22, Material.CLOCK, "对局已经开始", SlattUi.text("等这局结束再选队", SlattUi.MUTED)));
            this.backButton(53);
            return;
        }

        List<Map.Entry<String, TeamData.TeamTemplate>> teams = new ArrayList<>(this.teamManager.getJoinableTeams().entrySet());
        teams.sort(Comparator.<Map.Entry<String, TeamData.TeamTemplate>>comparingInt(e -> SlattTeams.indexOf(e.getKey())).thenComparing(Map.Entry::getKey));
        boolean few = teams.size() <= 4;
        int perPage = few ? 4 : 7;
        int pages = Math.max(1, (teams.size() + perPage - 1) / perPage);
        this.page = Math.floorMod(this.page, pages);
        List<Map.Entry<String, TeamData.TeamTemplate>> shown = teams.subList(this.page * perPage, Math.min(teams.size(), (this.page + 1) * perPage));

        for (int i = 0; i < shown.size(); i++) {
            // 四队以内隔一列放，两队时靠中间
            int column = few ? 1 + i * 2 + (shown.size() <= 2 ? 2 : 0) : 1 + i;
            this.addTeam(column, shown.get(i).getKey(), shown.get(i).getValue());
        }

        if (pages > 1) {
            this.addAction(SlattUi.button(51, Material.SPECTRAL_ARROW, "下一页", SlattUi.field("页码", this.page + 1 + "/" + pages)), args -> {
                this.page++;
                this.refresh();
            });
        }

        BingoTeam auto = this.active("auto");
        BingoParticipant me = this.teamManager.getPlayerAsParticipant(this.viewer);
        boolean inAuto = me != null && auto != null && auto.hasMember(me.getId());
        this.addAction(
            SlattUi.button(
                    45,
                    Material.ENDER_PEARL,
                    "随机分配",
                    SlattUi.text("开局时自动分到人少的队", SlattUi.MUTED),
                    SlattUi.field("等待分配", (auto == null ? 0 : auto.getMembers().size()) + " 人"),
                    inAuto ? SlattUi.text("✔ 你在这里", SlattUi.GOOD) : SlattUi.hint("点击选择")
                )
                .setGlowing(inAuto),
            args -> this.join("auto")
        );
        this.addAction(
            SlattUi.button(47, Material.OAK_DOOR, "不参加", SlattUi.text(me == null ? "你现在没有参加" : "退出队伍，这局不参赛", SlattUi.MUTED), SlattUi.hint("点击退出")), args -> {
                this.teamManager.removeMemberFromTeam(this.teamManager.getPlayerAsParticipant(this.viewer));
                this.refresh();
            }
        );
        this.backButton(53);
    }

    private void addTeam(int column, String id, TeamData.TeamTemplate template) {
        BingoTeam team = this.active(id);
        List<BingoParticipant> members = team == null
            ? List.of()
            : team.getMembers().stream().sorted(Comparator.comparing(BingoParticipant::getName)).toList();
        int max = this.teamManager.getMaxTeamSize();
        boolean mine = team != null && team.hasMember(this.viewer.getUniqueId());
        boolean full = members.size() >= max;
        Component status = mine
            ? SlattUi.text("✔ 你在这队", SlattUi.GOOD)
            : full ? SlattUi.text("已经满员", SlattUi.BAD) : SlattUi.hint("点击加入");
        Component name = template.nameComponent().color(template.color()).decorate(net.kyori.adventure.text.format.TextDecoration.BOLD);
        Component count = SlattUi.field("人数", members.size() + "/" + max);
        this.addAction(
            new ItemTemplate(column, 0, SlattUi.dyed(template.color(), "BANNER"), name, count, status).setGlowing(mine).setAmount(Math.max(1, members.size())),
            args -> this.join(id)
        );

        for (int row = 1; row <= MEMBER_ROWS; row++) {
            int slot = row * 9 + column;
            if (row == MEMBER_ROWS && members.size() > MEMBER_ROWS) {
                String more = "还有 " + (members.size() - MEMBER_ROWS + 1) + " 人";
                this.addAction(new ItemTemplate(slot, Material.PAPER, SlattUi.text(more, SlattUi.TEXT), status), args -> this.join(id));
            } else if (row <= members.size()) {
                BingoParticipant member = members.get(row - 1);
                Component memberName = SlattUi.text(member.getName(), template.color());
                ItemTemplate head = SlattUi.head(slot, member.sessionPlayer().orElse(null), member.getId(), member.getName(), memberName, name);
                this.addAction(head, args -> this.join(id));
            } else if (row <= max) {
                this.addAction(new ItemTemplate(slot, SlattUi.dyed(template.color(), "STAINED_GLASS_PANE"), SlattUi.text("空位", SlattUi.MUTED), status), args -> this.join(id));
            }
        }
    }

    private BingoTeam active(String id) {
        return this.teamManager.getActiveTeams().getById(id).orElse(null);
    }

    private void join(String teamId) {
        if (!this.session.isRunning() && this.session.hasPlayer(this.viewer)) {
            BingoParticipant participant = this.teamManager.getPlayerAsParticipant(this.viewer);
            this.teamManager.addMemberToTeam(participant != null ? participant : new BingoPlayer(this.viewer, this.session), teamId);
            if (this.teamManager.getPlayerAsParticipant(this.viewer) != null) {
                SlattRules.give(this.viewer, this.session.settingsBuilder.view());
            }
        }

        this.refresh();
    }
}
