package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.gameloop.phase.BingoGame;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** 一名选手：上面是背包（只能看），最下面是操作。 */
public class SlattPlayerMenu extends SlattMenu {
    private final BingoSession session;
    private final BingoParticipant participant;

    public SlattPlayerMenu(MenuBoard board, BingoSession session, BingoParticipant participant) {
        super(board, participant.getName(), 6);
        this.session = session;
        this.participant = participant;
    }

    @Override
    protected void draw() {
        Player target = this.participant.sessionPlayer().orElse(null);
        this.addItem(SlattPlayersMenu.head(44, this.session, this.participant));
        this.backButton(49);
        if (target == null) {
            this.addItem(SlattUi.button(22, Material.CLOCK, "不在线", SlattUi.text("上线后可以看背包", SlattUi.MUTED)));
        } else {
            this.drawInventory(target);
            this.drawActions(target);
        }

        this.addAction(
            SlattUi.button(53, Material.BARRIER, "移出对局", SlattUi.text("退出队伍，对局中会变成旁观", SlattUi.MUTED), SlattUi.hint("按住 Shift 点击，确认移出")), args -> {
                if (args.clickType().isShiftClick()) {
                    this.session.withdraw(this.participant);
                    this.close(args.player());
                }
            }
        );
    }

    private void drawInventory(Player target) {
        ItemStack[] contents = target.getInventory().getContents();

        // 前三行是背包，第四行是快捷栏，第五行是装备和副手
        for (int i = 0; i < 36; i++) {
            this.addStack(i < 9 ? 27 + i : i - 9, contents[i]);
        }

        for (int i = 0; i < 4; i++) {
            this.addStack(36 + i, contents[39 - i]);
        }

        this.addStack(40, contents[40]);
    }

    private void drawActions(Player target) {
        if (!target.equals(this.viewer)) {
            this.addAction(
                SlattUi.button(45, Material.ENDER_PEARL, "传送过去", SlattUi.hint("左键传送过去"), SlattUi.hint("右键看第一人称")), args -> {
                    this.getMenuBoard().closeAll(this.viewer);
                    SlattCamera.follow(this.viewer, target.getUniqueId(), args.clickType().isRightClick());
                }
            );
            this.addAction(
                SlattUi.button(46, Material.LEAD, "拉到我身边", SlattUi.text("选手卡住时用", SlattUi.MUTED), SlattUi.hint("按住 Shift 点击，确认")), args -> {
                    if (args.clickType().isShiftClick() && target.isOnline() && !target.isDead()) {
                        target.teleport(this.viewer);
                        target.sendMessage(SlattUi.text("裁判把你传送到了身边。", SlattUi.GOLD));
                    }
                }
            );
        }

        if (SlattStandings.game(this.session) instanceof BingoGame game) {
            this.addAction(
                SlattUi.button(51, Material.FILLED_MAP, "补发卡片", SlattUi.text("任务卡和规则卡各一张，旧的收回", SlattUi.MUTED), SlattUi.hint("点击补发")),
                args -> game.giveCard(this.participant)
            );
        }
    }
}
