package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.settings.BingoSettings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.entity.Player;

/** /bingo about：聊天栏里的名片。 */
public final class SlattAbout {
    private static final int LINE = 70;

    private SlattAbout() {
    }

    public static void send(Player player, BingoSession session) {
        player.sendMessage(build(BingoReloaded.getInstance().getPluginMeta().getVersion(), SlattStandings.settings(session), session.isRunning()));
    }

    private static Component build(String version, BingoSettings settings, boolean running) {
        return Component.text()
            .append(SlattUi.divider(LINE))
            .append(Component.text("\n\n"))
            .append(Component.text("  ")).append(SlattUi.brand("✦ SLATT BINGO"))
            .append(SlattUi.text("  v" + version, SlattUi.DIM))
            .append(SlattUi.text("\n  收集物品，抢先完成你的卡片\n\n", SlattUi.MUTED))
            .append(row(running ? "本局" : "下一局", SlattUi.text(modeLine(settings), SlattUi.TEXT).append(SlattUi.text("  " + SlattRules.goal(settings), SlattUi.GOLD))))
            .append(row("开发", SlattUi.text("Jinkra", SlattUi.TEXT)))
            .append(row("卡组", SlattUi.text("Happy", SlattUi.TEXT)))
            .append(
                row(
                    "联系",
                    SlattUi.text("jinkra.slatt.cn", SlattUi.TEXT)
                        .clickEvent(ClickEvent.openUrl("https://jinkra.slatt.cn"))
                        .hoverEvent(HoverEvent.showText(SlattUi.text("点击打开", SlattUi.GOLD)))
                )
            )
            .append(row("基于", SlattUi.text("BingoReloaded", SlattUi.TEXT).append(SlattUi.text("  steaf23", SlattUi.DIM))))
            .append(Component.text("\n  "))
            .append(button("看规则", "/bingo rules"))
            .append(Component.text("  "))
            .append(button(running ? "看任务卡" : "选队伍", "/bingo"))
            .append(Component.text("\n\n").append(SlattUi.divider(LINE)))
            .build();
    }

    private static String modeLine(BingoSettings settings) {
        return SlattRules.plain(settings.mode().asComponent()) + " " + SlattRules.size(settings);
    }

    private static Component row(String name, Component value) {
        return Component.text().append(SlattUi.text("  ▎", SlattUi.ORANGE)).append(SlattUi.text(name + (name.length() == 2 ? "　" : "") + "  ", SlattUi.MUTED)).append(value).append(Component.newline()).build();
    }

    private static Component button(String name, String command) {
        return SlattUi.bold("[ " + name + " ]", SlattUi.GOLD)
            .clickEvent(ClickEvent.runCommand(command))
            .hoverEvent(HoverEvent.showText(SlattUi.text(command, SlattUi.TEXT)));
    }
}
