package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.data.config.BingoConfigurationData;
import io.github.steaf23.bingoreloaded.data.config.BingoOptions;
import io.github.steaf23.bingoreloaded.gui.inventory.EffectOptionFlags;
import io.github.steaf23.bingoreloaded.settings.BingoGamemode;
import io.github.steaf23.bingoreloaded.settings.BingoSettings;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import io.github.steaf23.playerdisplay.util.PDCHelper;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.persistence.PersistentDataType;

/** 规则卡片：一本按当前模式和参数写出来的书。文字要和计分、胜负的代码保持一致。 */
public final class SlattRules {
    public static final String COMPARE_KEY = "rules";
    /** 快捷栏第二格。 */
    private static final int SLOT = 1;
    // 书页底色是米黄，用深色字
    private static final TextColor INK = TextColor.color(0x2F2F36);
    private static final TextColor INK_SOFT = TextColor.color(0x78716C);
    private static final TextColor INK_GOOD = TextColor.color(0x15803D);
    private static final TextColor INK_TITLE = TextColor.color(0xC2410C);
    private static final TextColor INK_STRONG = TextColor.color(0x1D4ED8);
    private static final TextColor INK_BAD = TextColor.color(0xB91C1C);

    private SlattRules() {
    }

    public static boolean isRules(ItemStack stack) {
        return ItemTemplate.isCompareKeyEqual(stack, COMPARE_KEY);
    }

    /** 发一张新的，替换掉旧的。背包满了就不发，玩家还能用 /bingo rules 看。 */
    public static void give(Player player, BingoSettings settings) {
        if (isRules(player.getItemOnCursor())) {
            player.setItemOnCursor(null);
        }

        PlayerInventory inventory = player.getInventory();
        int slot = slotOf(player);
        if (slot < 0) {
            slot = makeRoom(inventory);
        }

        if (slot >= 0) {
            inventory.setItem(slot, item(settings));
        }
    }

    /** 腾出第二格：后面有空位就把那几格往右挪一格，快捷栏满了就用别的空格子。 */
    private static int makeRoom(PlayerInventory inventory) {
        int free = SLOT;

        while (free < 9 && !isEmpty(inventory.getItem(free))) {
            free++;
        }

        if (free == 9) {
            return inventory.firstEmpty();
        }

        for (int i = free; i > SLOT; i--) {
            inventory.setItem(i, inventory.getItem(i - 1));
        }

        return SLOT;
    }

    /** 设置改了，把手里的卡换成新内容。 */
    public static void update(Player player, BingoSettings settings) {
        int slot = slotOf(player);
        if (slot >= 0) {
            player.getInventory().setItem(slot, item(settings));
        }
    }

    public static void take(Player player) {
        if (isRules(player.getItemOnCursor())) {
            player.setItemOnCursor(null);
        }

        for (int slot = slotOf(player); slot >= 0; slot = slotOf(player)) {
            player.getInventory().setItem(slot, null);
        }
    }

    public static void open(Player player, BingoSettings settings) {
        player.openBook(item(settings));
    }

    private static int slotOf(Player player) {
        ItemStack[] contents = player.getInventory().getContents();

        for (int i = 0; i < contents.length; i++) {
            if (isRules(contents[i])) {
                return i;
            }
        }

        return -1;
    }

    private static boolean isEmpty(ItemStack stack) {
        return stack == null || stack.getType().isAir();
    }

    public static ItemStack item(BingoSettings settings) {
        BingoConfigurationData config = BingoReloaded.getInstance().config();
        List<Component> lore = new ArrayList<>();
        lore.add(SlattUi.field("模式", settings.mode().asComponent().append(SlattUi.text(" " + size(settings), SlattUi.TEXT))));
        lore.add(SlattUi.field("获胜", SlattUi.bold(goal(settings), SlattUi.GOLD)));
        lore.add(SlattUi.field("时间", settings.useCountdown() ? settings.countdownDuration() + " 分钟" : "不限时"));
        lore.add(SlattUi.hint("右键翻开"));
        return new ItemTemplate(Material.WRITTEN_BOOK, SlattUi.brand("✦ 规则书"), lore.toArray(Component[]::new)).setCompareKey(COMPARE_KEY).addMetaModifier(meta -> {
            if (meta instanceof BookMeta book) {
                book.setTitle("规则书");
                book.setAuthor("SLATT");
                book.addPages(pages(settings, config).toArray(Component[]::new));
                // 和套件物品一样，不能拿来完成任务
                book.getPersistentDataContainer().set(PDCHelper.createKey("kit.kit_item"), PersistentDataType.BOOLEAN, true);
            }

            return meta;
        }).buildItem();
    }

    public static String plain(Component text) {
        return PlainTextComponentSerializer.plainText().serialize(text);
    }

    /** 模式名去掉“模式”两个字，旁边已经有标题时用。 */
    public static String modeName(BingoSettings settings) {
        return plain(settings.mode().asComponent()).replace("模式", "");
    }

    static String size(BingoSettings settings) {
        return settings.size().size + "x" + settings.size().size;
    }

    /** 一句话的获胜目标，计分板和卡片共用。 */
    public static String goal(BingoSettings settings) {
        return switch (settings.mode()) {
            case REGULAR -> "先到 " + settings.winScore() + " 分";
            case LINE -> settings.effectiveLineGoal() == 1 ? "先连成一条线" : "先连成 " + settings.effectiveLineGoal() + " 条线";
            case COMPLETE -> "先完成 " + Math.min(settings.completeGoal(), settings.size().fullCardSize) + " 项";
            case HOTSWAP -> settings.useScoreAsWinCondition() ? "先完成 " + settings.hotswapGoal() + " 项" : "时间到时完成最多";
            case LOCKOUT -> "抢到最多任务";
        };
    }

    static List<Component> pages(BingoSettings settings, BingoConfigurationData config) {
        List<Page> chapters = new ArrayList<>();
        chapters.add(win(settings));
        chapters.add(score(settings, config));
        chapters.add(time(settings));
        chapters.add(death(settings, config));
        chapters.add(start(settings, config));
        chapters.add(card(settings));
        chapters.add(commands(config));
        List<Component> pages = new ArrayList<>();
        pages.add(cover(settings, chapters));
        chapters.forEach(page -> pages.add(page.build()));
        return pages;
    }

    /** 封面加目录，正好 14 行。 */
    private static Component cover(BingoSettings settings, List<Page> chapters) {
        Component text = Component.empty()
            .append(center("✦ SLATT BINGO ✦", INK_TITLE, true))
            .append(center("规 则 书", INK, false))
            .append(rule())
            .append(center(plain(settings.mode().asComponent()) + " " + size(settings), INK, false))
            .append(center(goal(settings), INK_STRONG, true))
            .append(rule())
            .append(SlattUi.text("目录", INK_TITLE).append(SlattUi.text("  点一下就翻到\n", INK_SOFT)));

        for (int i = 0; i < chapters.size(); i++) {
            int number = i + 2;
            text = text.append(
                Component.empty()
                    .append(SlattUi.text(" " + (i + 1) + "  ", INK_TITLE))
                    .append(SlattUi.text(chapters.get(i).title + (i + 1 < chapters.size() ? "\n" : ""), INK))
                    .clickEvent(ClickEvent.changePage(number))
                    .hoverEvent(HoverEvent.showText(SlattUi.text("翻到第 " + number + " 页", SlattUi.GOLD)))
            );
        }

        return text.font(SlattUi.THIN);
    }

    private static Page win(BingoSettings settings) {
        Page page = new Page("怎么赢").strong(goal(settings).replace(" ", "") + "的队赢").gap();
        switch (settings.mode()) {
            case REGULAR -> page.cards(settings);
            case LINE -> page.line("横、竖、斜都算一条线。").cards(settings);
            case COMPLETE -> page.cards(settings).line("不看连线。");
            case LOCKOUT -> page.line("所有队伍抢同一张卡。")
                .gap()
                .line("追不上的队会被淘汰，")
                .line("它完成的任务作废。")
                .gap()
                .line("只剩两队时，")
                .line("抢到过半的有效任务就赢。");
            case HOTSWAP -> page.line("所有队伍抢同一张卡。").line("不看连线。");
        }

        return page;
    }

    private static Page score(BingoSettings settings, BingoConfigurationData config) {
        Page page = new Page(settings.mode() == BingoGamemode.REGULAR ? "怎么得分" : "怎么算完成");
        switch (settings.mode()) {
            case REGULAR -> page.good("+1  拿到任务物品")
                .bad("-1  物品丢了")
                .good("+5  连成一条线")
                .gap()
                .line("全队没人带着才算丢，")
                .line("找回来再加1分。")
                .gap()
                .line("同一条线先连先得分：")
                .line("第二队+4，第三队+3，")
                .line("之后+1，不会收回。");
            case LINE, COMPLETE -> page.strong("拿到任务物品就完成").gap().line("之后用掉、丢掉都没关系。");
            case LOCKOUT -> page.strong("拿到任务物品就完成").gap().line("只归最先完成的那一队。").line("之后用掉、丢掉都没关系。");
            case HOTSWAP -> {
                page.strong("拿到任务物品就完成").gap().line("只归最先完成的那一队。").line("完成的任务过一会儿换新。");
                if (settings.expireHotswapTasks()) {
                    page.bad("任务过期也会换新。");
                }
            }
        }

        if (config.getOptionValue(BingoOptions.REMOVE_TASK_ITEMS)) {
            page.bad("完成时物品会被收走。");
        }

        return page;
    }

    private static Page time(BingoSettings settings) {
        Page page = new Page("时间");
        if (settings.useCountdown()) {
            page.strong("限时" + settings.countdownDuration() + "分钟").gap();
            if (settings.mode() == BingoGamemode.REGULAR) {
                page.line("时间到，分数最高的队赢。").line("最高分打平就没有胜者。");
            } else if (settings.mode() == BingoGamemode.LINE) {
                page.line("时间到，连线最多的队赢。")
                    .line("一样多就比谁的下一条线")
                    .line("更接近连成。")
                    .gap()
                    .line("还打平就加赛，")
                    .line("先拿到指定物品的队赢。");
            } else {
                page.line("时间到，完成最多的队赢。").line("打平就加赛，").line("先拿到指定物品的队赢。");
            }

            if (settings.mode() != BingoGamemode.HOTSWAP || settings.useScoreAsWinCondition()) {
                page.gap().line("时间没到也能提前赢。");
            }
        } else {
            page.strong("不限时").gap().line("分出胜负为止。");
        }

        if (settings.mode() == BingoGamemode.LOCKOUT) {
            page.line("任务做完没分出胜负，").line("也会加赛。");
        }

        return page;
    }

    private static Page death(BingoSettings settings, BingoConfigurationData config) {
        Page page = new Page("死亡和掉线");
        if (settings.effects().contains(EffectOptionFlags.KEEP_INVENTORY)) {
            page.good("死亡不掉落");
        } else {
            page.bad("死亡随机掉1～2格").line("掉在原地，能捡回来，").line("其余物品都还在。").line("任务卡和规则书不会掉。");
        }

        if (config.getOptionValue(BingoOptions.TELEPORT_AFTER_DEATH)) {
            page.line("复活后点聊天栏能传回去。");
        }

        page.gap();
        if (settings.mode() == BingoGamemode.REGULAR) {
            page.line("掉线60秒内不扣分，").line("随时能回来。");
        } else {
            page.line("掉线后随时能回来接着打。");
        }

        if (config.getOptionValue(BingoOptions.END_GAME_WITHOUT_TEAMS)) {
            page.line("对手全离开60秒，").line("留下的队伍赢。");
        }

        return page;
    }

    private static Page start(BingoSettings settings, BingoConfigurationData config) {
        Page page = new Page("开局配置")
            .line("套件  ", settings.kit().getDisplayName())
            .line("每队  ", Component.text("最多 " + settings.maxTeamSize() + " 人"))
            .line(
                "效果  ",
                settings.effects().isEmpty()
                    ? Component.text("无")
                    : Component.text(Arrays.stream(EffectOptionFlags.effectsToText(settings.effects())).map(SlattRules::plain).map(String::trim).collect(Collectors.joining("、")))
            )
            .gap()
            .line("套件里的东西不算完成。");
        if (config.getOptionValue(BingoOptions.SLATT_PREVENT_FRIENDLY_FIRE)) {
            page.line("队友之间打不出伤害。");
        }

        return page;
    }

    /** 要和 BingoCardMapRenderer、SlattCardPainter 画的一致。 */
    private static Page card(BingoSettings settings) {
        Page page = new Page("看懂任务卡");
        switch (settings.mode()) {
            case REGULAR, LINE -> {
                page.line("打勾  ", Component.text("已经完成")).line("白框  ", Component.text("已连成的线")).line("金框  ", Component.text("再做这格就连线"));
                if (settings.mode() == BingoGamemode.REGULAR) {
                    page.line("红框  ", Component.text("物品丢了"));
                }
            }
            case COMPLETE -> page.line("打勾  ", Component.text("已经完成"));
            case LOCKOUT -> page.line("打勾  ", Component.text("自己队抢到")).line("有底色  ", Component.text("那队抢走了")).line("灰叉  ", Component.text("任务作废"));
            case HOTSWAP -> page.line("打勾  ", Component.text("自己队抢到"))
                .line("有底色  ", Component.text("那队抢走了"))
                .line("灰叉  ", Component.text("过期，等换新"))
                .line("顶上横条  ", Component.text("倒计时"));
        }

        return page.line("最下面  ", Component.text("各队进度")).gap().line("卡片在副手，").line("右键打开能看物品名字。");
    }

    private static Page commands(BingoConfigurationData config) {
        Page page = new Page("常用指令").command("/bingo", "任务卡").command("/bingo rules", "规则书").command("/bingo getcard", "补发卡片");
        if (config.getOptionValue(BingoOptions.TELEPORT_AFTER_DEATH)) {
            page.command("/bingo back", "回死亡地点");
        }

        return page.line("点一下就能用。").gap().line("/bingo leave  ", Component.text("退出这局")).line("退出后不能自己回来。");
    }

    private static Component rule() {
        return Component.text(" ".repeat(28) + "\n", TextColor.color(0xD97706)).decorate(TextDecoration.STRIKETHROUGH);
    }

    /** 细体字：汉字宽 9，其他宽 5，加粗多 1；一页宽 114，空格宽 4。 */
    private static Component center(String text, TextColor color, boolean bold) {
        int width = text.codePoints().map(c -> (c == ' ' ? 4 : c < 0x2000 ? 5 : 9) + (bold ? 1 : 0)).sum();
        Component line = bold ? SlattUi.bold(text, color) : SlattUi.text(text, color);
        return Component.text(" ".repeat(Math.max(0, (114 - width) / 8))).append(line).append(Component.newline());
    }

    /**
     * 一章一页：标题两行，内容最多 11 行，最后一行回目录。
     * 内容按一行最多 12 个汉字手工断好，加粗最多 11 个；
     * 空格会让客户端提前换行，句子里别用。
     */
    private static final class Page {
        final String title;
        private Component text;
        private int lines;

        Page(String title) {
            this.title = title;
            this.text = Component.empty().append(SlattUi.bold("✦ " + title, INK_TITLE)).append(Component.newline()).append(rule());
        }

        Page strong(String line) {
            return this.add(SlattUi.bold(line, INK_STRONG));
        }

        Page good(String line) {
            return this.add(SlattUi.bold(line, INK_GOOD));
        }

        Page bad(String line) {
            return this.add(SlattUi.bold(line, INK_BAD));
        }

        Page line(String line) {
            return this.add(SlattUi.text(line, INK));
        }

        Page line(String name, Component value) {
            return this.add(SlattUi.text(name, INK_SOFT).append(value.color(INK_STRONG)));
        }

        Page command(String command, String what) {
            return this.add(
                SlattUi.text(command, INK_STRONG).append(SlattUi.text("  " + what, INK)).clickEvent(ClickEvent.runCommand(command)).hoverEvent(HoverEvent.showText(SlattUi.text("点击使用", SlattUi.GOLD)))
            );
        }

        Page cards(BingoSettings settings) {
            return settings.differentCardPerTeam() ? this.line("每队卡片不同，").line("各做各的。") : this.line("各队卡片一样，").line("各做各的，互不影响。");
        }

        Page gap() {
            this.lines++;
            this.text = this.text.append(Component.newline());
            return this;
        }

        private Page add(Component line) {
            this.lines++;
            this.text = this.text.append(line).append(Component.newline());
            return this;
        }

        Component build() {
            return (this.lines <= 10 ? this.text.append(Component.newline()) : this.text)
                .append(SlattUi.text("‹ 回目录", INK_TITLE).clickEvent(ClickEvent.changePage(1)).hoverEvent(HoverEvent.showText(SlattUi.text("翻回第 1 页", SlattUi.GOLD))))
                .font(SlattUi.THIN);
        }
    }
}
