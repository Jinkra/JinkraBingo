package io.github.steaf23.bingoreloaded.slatt;

import org.bukkit.Location;
import com.destroystokyo.paper.profile.PlayerProfile;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.playerdisplay.PlayerDisplay;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.util.HSVLike;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.Nullable;

/** 菜单和计分板共用的配色与小部件。 */
public final class SlattUi {
    public static final TextColor GOLD = TextColor.color(0xFFD54A);
    public static final TextColor ORANGE = TextColor.color(0xFF6B4A);
    public static final TextColor TEXT = TextColor.color(0xE4E4E7);
    public static final TextColor MUTED = TextColor.color(0xA1A1AA);
    public static final TextColor DIM = TextColor.color(0x63636B);
    public static final TextColor GOOD = TextColor.color(0x5EE68A);
    public static final TextColor BAD = TextColor.color(0xFF6B6B);
    /** 没填的方格。 */
    private static final TextColor EMPTY = TextColor.color(0x3F3F46);
    /** 细体字：默认字体里汉字细、数字粗，混排很乱，这个字体两者一样细。 */
    public static final Key THIN = Key.key("minecraft", "uniform");
    private static final String RIGHT_MARK = "slatt:right";
    private static final TextColor[] RANK_COLORS = {GOLD, TextColor.color(0xD4D9E2), TextColor.color(0xE09A5F)};
    private static final Material[] RANK_ICONS = {Material.GOLD_INGOT, Material.IRON_INGOT, Material.COPPER_INGOT};
    private static final Map<String, Integer> DYES = new LinkedHashMap<>();
    private static final Map<Integer, String> NAMED_DYES = new HashMap<>();

    static {
        DYES.put("WHITE", 0xF9FFFE);
        DYES.put("ORANGE", 0xF9801D);
        DYES.put("MAGENTA", 0xC74EBD);
        DYES.put("LIGHT_BLUE", 0x3AB3DA);
        DYES.put("YELLOW", 0xFED83D);
        DYES.put("LIME", 0x80C71F);
        DYES.put("PINK", 0xF38BAA);
        DYES.put("CYAN", 0x169C9C);
        DYES.put("PURPLE", 0x8932B8);
        DYES.put("BLUE", 0x3C44AA);
        DYES.put("BROWN", 0x835432);
        DYES.put("GREEN", 0x5E7C16);
        DYES.put("RED", 0xB02E26);
        NAMED_DYES.put(NamedTextColor.RED.value(), "RED");
        NAMED_DYES.put(NamedTextColor.DARK_RED.value(), "RED");
        NAMED_DYES.put(NamedTextColor.GOLD.value(), "ORANGE");
        NAMED_DYES.put(NamedTextColor.YELLOW.value(), "YELLOW");
        NAMED_DYES.put(NamedTextColor.GREEN.value(), "LIME");
        NAMED_DYES.put(NamedTextColor.DARK_GREEN.value(), "GREEN");
        NAMED_DYES.put(NamedTextColor.AQUA.value(), "LIGHT_BLUE");
        NAMED_DYES.put(NamedTextColor.DARK_AQUA.value(), "CYAN");
        NAMED_DYES.put(NamedTextColor.BLUE.value(), "BLUE");
        NAMED_DYES.put(NamedTextColor.DARK_BLUE.value(), "BLUE");
        NAMED_DYES.put(NamedTextColor.LIGHT_PURPLE.value(), "MAGENTA");
        NAMED_DYES.put(NamedTextColor.DARK_PURPLE.value(), "PURPLE");
    }

    private SlattUi() {
    }

    public static Component text(String text, TextColor color) {
        return Component.text(text, color);
    }

    public static Component bold(String text, TextColor color) {
        return Component.text(text, color).decorate(TextDecoration.BOLD);
    }

    /** 金橙渐变的大标题字。 */
    public static Component brand(String text) {
        return PlayerDisplay.MINI_BUILDER.deserialize("<gradient:#FFD54A:#FF6B4A><bold>" + PlayerDisplay.MINI_BUILDER.escapeTags(text));
    }

    /** 菜单标题。箱子界面底色是浅灰，所以用深色字。 */
    public static Component title(String page) {
        return Component.text()
            .append(titlePrefix())
            .append(text(page, TextColor.color(0x2F2F36)))
            .build();
    }

    public static Component titlePrefix() {
        return Component.text().append(bold("SLATT Bingo", TextColor.color(0xC2410C))).append(text(" - ", TextColor.color(0x6A6A6A))).build();
    }

    public static Component field(String name, String value) {
        return field(name, text(value, TEXT));
    }

    public static Component field(String name, Component value) {
        return Component.text().append(text(name + "  ", MUTED)).append(value).build();
    }

    /** 按钮说明最下面的操作提示。 */
    public static Component hint(String text) {
        return text("▶ " + text, GOLD);
    }

    public static Component bar(TextColor color, int value, int max, int cells) {
        int filled = max <= 0 ? 0 : Math.clamp(Math.round((float)value * cells / max), value > 0 ? 1 : 0, cells);
        return Component.text().append(text("■".repeat(filled), color)).append(text("■".repeat(cells - filled), EMPTY)).build();
    }

    /** 一条连续的进度条，长度按空格数算。 */
    public static Component progress(TextColor color, int value, int max, int cells) {
        int filled = Math.clamp(Math.round((float)value * cells / max), value > 0 ? 1 : 0, cells);
        return Component.empty()
            .decorate(TextDecoration.STRIKETHROUGH)
            .append(text(" ".repeat(filled), color))
            .append(text(" ".repeat(cells - filled), EMPTY));
    }

    /** 白天天空亮，计分板的灰字看不清：文字调亮，再加一层阴影。 */
    public static Component daylight(Component text) {
        return brighten(text).shadowColor(ShadowColor.shadowColor(0, 0, 0, 200));
    }

    private static Component brighten(Component text) {
        if (text.hasDecoration(TextDecoration.STRIKETHROUGH)) {
            return text;
        }

        // 方格不加阴影，不然格子之间的缝会被填掉
        if (text instanceof TextComponent t && t.content().startsWith("■")) {
            text = text.shadowColor(ShadowColor.none());
        }

        TextColor color = text.color();
        if (color != null && !color.equals(EMPTY)) {
            // 灰字提到接近白色，彩色只略微提亮，免得认不出是哪一队
            text = text.color(TextColor.lerp(color.asHSV().s() < 0.15F ? 0.7F : 0.2F, color, NamedTextColor.WHITE));
        }

        return text.children().isEmpty() ? text : text.children(text.children().stream().map(SlattUi::brighten).toList());
    }

    /** 从金色渐隐的横线，长度按空格数算。MiniMessage 的渐变对空格不起作用，所以分段上色。 */
    public static Component divider(int spaces) {
        Component line = Component.empty().decorate(TextDecoration.STRIKETHROUGH);

        for (int i = 0; i < spaces; i++) {
            float at = (float)i / spaces;
            TextColor color = at < 0.4F ? TextColor.lerp(at / 0.4F, GOLD, ORANGE) : TextColor.lerp((at - 0.4F) / 0.6F, ORANGE, EMPTY);
            line = line.append(Component.text(" ", color));
        }

        return line;
    }

    /** 计分板的一行：左边文字，右边贴着边框显示。 */
    public static Component line(Component left, Component right) {
        return Component.empty().append(left).append(right.insertion(RIGHT_MARK));
    }

    /** 从一行里取出右侧部分；found[0] 收到右侧内容，返回剩下的左侧。 */
    public static Component splitRight(Component line, Component[] found) {
        List<Component> children = new ArrayList<>();
        boolean changed = false;

        for (Component child : line.children()) {
            if (RIGHT_MARK.equals(child.insertion())) {
                found[0] = child.insertion(null);
                changed = true;
            } else {
                Component stripped = splitRight(child, found);
                changed |= stripped != child;
                children.add(stripped);
            }
        }

        return changed ? line.children(children) : line;
    }

    public static ItemTemplate button(int slot, Material material, String name, Component... lore) {
        return new ItemTemplate(slot, material, bold(name, GOLD), lore);
    }

    public static ItemTemplate pane(int slot, Material material) {
        return new ItemTemplate(slot, material, null).addMetaModifier(meta -> {
            meta.setHideTooltip(true);
            return meta;
        });
    }

    /** 带皮肤的玩家头像。 */
    public static ItemTemplate head(int slot, Player player, Component name, Component... lore) {
        return head(slot, player, player.getUniqueId(), player.getName(), name, lore);
    }

    /** player 不在线时传 null，按名字找皮肤。 */
    public static ItemTemplate head(int slot, @Nullable Player player, UUID id, String playerName, Component name, Component... lore) {
        return new ItemTemplate(slot, Material.PLAYER_HEAD, name, lore).addMetaModifier(meta -> {
            PlayerProfile profile = SlattSkins.profile(player, id, playerName);
            if (meta instanceof SkullMeta skull && profile != null) {
                skull.setPlayerProfile(profile);
            }

            return meta;
        });
    }

    /** 和队伍颜色对应的方块，suffix 例如 STAINED_GLASS_PANE、BANNER。 */
    public static Material dyed(TextColor color, String suffix) {
        String dye = NAMED_DYES.get(color.value());
        if (dye == null) {
            dye = DYES.entrySet().stream().min(Comparator.comparingDouble(e -> distance(color, e.getValue()))).orElseThrow().getKey();
        }

        return Material.valueOf(dye + "_" + suffix);
    }

    /** 主要比色相，红色和橙色只比 RGB 会认错。 */
    private static double distance(TextColor a, int rgb) {
        HSVLike x = a.asHSV();
        HSVLike y = TextColor.color(rgb).asHSV();
        double hue = Math.abs(x.h() - y.h());
        return Math.min(hue, 1.0 - hue) * 6.0 * Math.min(x.s(), y.s()) + Math.abs(x.s() - y.s()) + Math.abs(x.v() - y.v()) * 0.5;
    }

    public static Component place(Location at) {
        String world = switch (at.getWorld().getEnvironment()) {
            case NETHER -> "下界";
            case THE_END -> "末地";
            default -> "主世界";
        };
        return text(world + " " + at.getBlockX() + ", " + at.getBlockY() + ", " + at.getBlockZ(), TEXT);
    }

    /** 人数小方块，一格一人；上限太大时只写数字。 */
    public static Component seats(TextColor color, int used, int max) {
        return max > 6 ? text(used + "/" + max, used == 0 ? DIM : TEXT) : bar(color, used, max, max);
    }

    public static TextColor rankColor(int rank) {
        return rank <= RANK_COLORS.length ? RANK_COLORS[rank - 1] : MUTED;
    }

    public static Material rankIcon(int rank) {
        return rank <= RANK_ICONS.length ? RANK_ICONS[rank - 1] : Material.COAL;
    }

    public static Component teamName(BingoTeam team) {
        return team.getName().color(team.getColor());
    }

    public static Component mark(TextColor color) {
        return text("▌", color);
    }

    public static Component none(String text) {
        return Component.text(text, NamedTextColor.DARK_GRAY);
    }
}
