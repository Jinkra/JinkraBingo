package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** 玩家数据：所有参赛者，按队伍排。 */
public class SlattPlayersMenu extends SlattMenu {
    private static final int PER_PAGE = 45;
    private final BingoSession session;
    private int page;

    public SlattPlayersMenu(MenuBoard board, BingoSession session) {
        super(board, "玩家数据", 6);
        this.session = session;
    }

    @Override
    protected void draw() {
        List<BingoParticipant> players = new ArrayList<>(this.session.teamManager.getParticipants());
        players.removeIf(p -> p.getTeam() == null);
        players.sort(
            Comparator.<BingoParticipant>comparingInt(p -> SlattTeams.indexOf(p.getTeam().getIdentifier()))
                .thenComparing(p -> p.getTeam().getIdentifier())
                .thenComparing(BingoParticipant::getName)
        );
        if (players.isEmpty()) {
            this.addItem(SlattUi.button(22, Material.CLOCK, "现在没有人参赛", SlattUi.text("有人加入后会显示在这里", SlattUi.MUTED)));
        }

        int pages = Math.max(1, (players.size() + PER_PAGE - 1) / PER_PAGE);
        this.page = Math.floorMod(this.page, pages);

        for (int i = 0; i < PER_PAGE && this.page * PER_PAGE + i < players.size(); i++) {
            BingoParticipant participant = players.get(this.page * PER_PAGE + i);
            this.addAction(
                head(i, this.session, participant).addDescription("open", 10, SlattUi.hint("点击看背包和操作")),
                args -> new SlattPlayerMenu(this.getMenuBoard(), this.session, participant).open(args.player())
            );
        }

        if (pages > 1) {
            this.addAction(SlattUi.button(51, Material.SPECTRAL_ARROW, "下一页", SlattUi.field("页码", this.page + 1 + "/" + pages)), args -> {
                this.page++;
                this.refresh();
            });
        }

        this.backButton(49);
    }

    /** 带各项数据的头像。 */
    static ItemTemplate head(int slot, BingoSession session, BingoParticipant participant) {
        BingoTeam team = participant.getTeam();
        Player online = participant.sessionPlayer().orElse(null);
        List<Component> lore = new ArrayList<>();
        if (team != null) {
            lore.add(SlattUi.field("队伍", SlattUi.teamName(team)));
        }

        if (online == null) {
            lore.add(SlattUi.none("不在线"));
        } else {
            lore.add(SlattUi.field("血量", online.isDead() ? SlattUi.text("等待复活", SlattUi.BAD) : SlattUi.text("❤ " + (int)Math.ceil(online.getHealth()), SlattUi.BAD)));
            lore.add(SlattUi.field("饱食", online.getFoodLevel() + " / 20"));
            lore.add(SlattUi.field("位置", SlattUi.place(online.getLocation())));
            lore.add(SlattUi.field("延迟", online.getPing() + " 毫秒"));
        }

        if (session.isRunning() && team != null) {
            lore.add(SlattUi.field("完成", participant.getAmountOfTaskCompleted() + " 项"));
            team.getCard().ifPresent(card -> card.getTasks()
                .stream()
                .filter(task -> task.getCompletedBy().filter(by -> by.getId().equals(participant.getId())).isPresent())
                .limit(8L)
                .forEach(task -> lore.add(Component.empty().append(SlattUi.text("  · ", SlattUi.DIM)).append(task.data.getName().color(SlattUi.TEXT)))));
        }

        return SlattUi.head(
            slot, online, participant.getId(), participant.getName(), SlattUi.bold(participant.getName(), team == null ? SlattUi.TEXT : team.getColor()), lore.toArray(Component[]::new)
        );
    }
}
