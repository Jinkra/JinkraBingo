package io.github.steaf23.bingoreloaded.gui.hud;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.data.ScoreboardData;
import io.github.steaf23.bingoreloaded.slatt.SlattUi;
import io.github.steaf23.playerdisplay.PlayerDisplay;
import io.github.steaf23.playerdisplay.scoreboard.PlayerHUD;
import io.github.steaf23.playerdisplay.scoreboard.SidebarHUD;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import me.clip.placeholderapi.PlaceholderAPI;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;

public class TemplatedPlayerHUD extends PlayerHUD {
    private final ScoreboardData.SidebarTemplate template;
    private static final Pattern ARG_PATTERN = Pattern.compile("\\{[a-zA-Z0-9_]+}");

    public TemplatedPlayerHUD(Player player, String initialTitle, ScoreboardData.SidebarTemplate template) {
        super(player.getUniqueId(), new SidebarHUD(Component.text(initialTitle)));
        this.template = template;
        this.update();
    }

    /** 每个玩家不同的内容，例如自己的队伍和名次。 */
    protected Map<String, Component[]> personalArguments(Player player) {
        return Map.of();
    }

    @Override
    public void update() {
        Player player = Bukkit.getPlayer(this.getPlayerId());
        if (player == null) {
            return;
        }

        World world = player.getWorld();
        boolean day = world.getEnvironment() == World.Environment.NORMAL && world.isDayTime();
        Component[] title = BingoMessage.convertForPlayer(this.template.title(), player);
        this.sidebar.setTitle(title.length == 0 ? Component.empty() : day ? SlattUi.daylight(title[0]) : title[0]);
        Map<String, Component[]> arguments = new HashMap<>(this.template.arguments());
        arguments.putAll(this.personalArguments(player));
        List<Component> left = new ArrayList<>();
        List<Component> right = new ArrayList<>();
        String[] lines = this.template.lines();

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            if (BingoReloaded.PLACEHOLDER_API_ENABLED) {
                line = PlaceholderAPI.setPlaceholders(player, line);
            }

            // {>} 右边的内容贴着计分板右边框显示
            String[] sides = line.split(Pattern.quote("{>}"), 2);
            List<Component> expanded = this.expand(sides[0], arguments);
            int room = Math.max(0, 15 - left.size() - (lines.length - i - 1));

            for (int n = 0; n < Math.min(room, expanded.size()); n++) {
                Component[] value = new Component[1];
                left.add(style(SlattUi.splitRight(expanded.get(n), value), day));
                right.add(value[0] == null ? null : style(value[0], day));
            }

            if (sides.length > 1 && !left.isEmpty()) {
                right.set(right.size() - 1, style(Component.join(JoinConfiguration.spaces(), this.expand(sides[1], arguments)), day));
            }
        }

        this.sidebar.setLines(left, right);
        super.update();
    }

    /** 细体字，白天换成更亮的配色。 */
    private static Component style(Component line, boolean day) {
        Component thin = Component.empty().font(SlattUi.THIN).append(line);
        return day ? SlattUi.daylight(thin) : thin;
    }

    /** 替换 {变量}；变量有多行时拆成多行，整行只有一个空变量时不占行。 */
    private List<Component> expand(String line, Map<String, Component[]> arguments) {
        List<Component> result = new ArrayList<>();
        Component current = Component.empty();
        boolean hasText = false;
        boolean hasArgument = false;
        Matcher matcher = ARG_PATTERN.matcher(line);
        int from = 0;

        while (matcher.find()) {
            String before = line.substring(from, matcher.start());
            if (!before.isEmpty()) {
                current = current.append(this.parse(before));
                hasText = true;
            }

            Component[] argument = arguments.getOrDefault(line.substring(matcher.start() + 1, matcher.end() - 1), new Component[0]);

            for (int i = 0; i < argument.length; i++) {
                if (i > 0) {
                    result.add(current);
                    current = Component.empty();
                }

                current = current.append(argument[i]);
                hasText = true;
            }

            hasArgument = true;
            from = matcher.end();
        }

        if (from < line.length()) {
            current = current.append(this.parse(line.substring(from)));
            hasText = true;
        }

        if (hasText || !hasArgument) {
            result.add(current);
        }

        return result;
    }

    private Component parse(String text) {
        return PlayerDisplay.MINI_BUILDER.deserialize(BingoMessage.convertConfigStringToSingleMini(text));
    }
}
