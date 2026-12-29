package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/** 裁判成员名单。 */
public class SlattRefereeMemberMenu extends SlattMemberMenu {
    public SlattRefereeMemberMenu(MenuBoard menuBoard) {
        super(menuBoard, "裁判成员");
    }

    @Override
    protected List<UUID> members() {
        return SlattReferees.all();
    }

    @Override
    protected Component[] about() {
        return new Component[]{
            SlattUi.text("可以用 /bingo admin 打开裁判面板", SlattUi.MUTED),
            SlattUi.text("也能用开始、结束、加赛这些指令", SlattUi.MUTED),
            SlattUi.text("可以同时参赛；这份名单只有 OP 能改", SlattUi.MUTED)
        };
    }

    @Override
    protected void toggle(UUID id, @Nullable Player target, Player admin) {
        if (!admin.isOp()) {
            admin.sendMessage(SlattUi.text("只有 OP 能改裁判名单。", SlattUi.BAD));
            return;
        }

        boolean added = !SlattReferees.isReferee(id);
        if (added) {
            SlattReferees.add(id);
        } else {
            SlattReferees.remove(id);
        }

        admin.sendMessage(SlattUi.text(name(id) + (added ? " 已设为裁判成员。" : " 已移出裁判成员。"), added ? SlattUi.GOLD : SlattUi.MUTED));
        if (target != null) {
            // 指令补全跟着权限变
            target.updateCommands();
            if (!target.equals(admin)) {
                if (added) {
                    target.sendMessage(
                        SlattUi.bold("你已成为裁判成员。", SlattUi.GOLD)
                            .append(SlattUi.text(" [打开裁判面板]", SlattUi.GOOD).clickEvent(ClickEvent.runCommand("/bingo admin")))
                    );
                } else {
                    // 面板可能还开着
                    this.getMenuBoard().closeAll(target);
                    target.sendMessage(SlattUi.text("你已不是裁判成员。", SlattUi.MUTED));
                }
            }
        }
    }
}
