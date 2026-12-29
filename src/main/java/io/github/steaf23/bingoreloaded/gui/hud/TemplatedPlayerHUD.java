package io.github.steaf23.bingoreloaded.gui.hud;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.data.ScoreboardData;
import io.github.steaf23.playerdisplay.PlayerDisplay;
import io.github.steaf23.playerdisplay.scoreboard.PlayerHUD;
import io.github.steaf23.playerdisplay.scoreboard.SidebarHUD;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import me.clip.placeholderapi.PlaceholderAPI;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class TemplatedPlayerHUD extends PlayerHUD {
    private final ScoreboardData.SidebarTemplate template;
    private static final Pattern ARG_PATTERN = Pattern.compile("\\{[a-zA-Z0-9_]+}");

    public TemplatedPlayerHUD(Player player, String initialTitle, ScoreboardData.SidebarTemplate template) {
        super(player.getUniqueId(), new SidebarHUD(Component.text(initialTitle)));
        this.template = template;
        this.update();
    }

    @Override
    public void update() {
        Player player = Bukkit.getPlayer(this.getPlayerId());
        if (player != null) {
            Component title = Component.empty();
            Component[] titleComponents = BingoMessage.convertForPlayer(this.template.title(), player);
            if (titleComponents.length > 0) {
                title = titleComponents[0];
            }

            this.sidebar.setTitle(title);
            this.sidebar.clear();
            int lineIndex = 0;
            List<Component> components = new ArrayList<>();

            for (String line : this.template.lines()) {
                if (BingoReloaded.PLACEHOLDER_API_ENABLED) {
                    line = PlaceholderAPI.setPlaceholders(player, line);
                }

                Matcher matcher = ARG_PATTERN.matcher(line);
                boolean appendToLastComponent = false;

                while (matcher.find()) {
                    String match = matcher.group();
                    String key = match.replace("{", "").replace("}", "");
                    String[] lineParts = line.split(Pattern.quote(match), 2);
                    String beforeMatch = lineParts[0];
                    String before = BingoMessage.convertConfigStringToSingleMini(beforeMatch);
                    Component componentToAdd;
                    if (appendToLastComponent) {
                        componentToAdd = components.removeLast();
                    } else {
                        componentToAdd = Component.empty();
                    }

                    Component var25 = componentToAdd.append(PlayerDisplay.MINI_BUILDER.deserialize(before));
                    appendToLastComponent = true;
                    Component[] argument = this.template.arguments().getOrDefault(key, new Component[0]);
                    if (argument.length != 0) {
                        for (Component arg : argument) {
                            if (15 - components.size() - (this.template.lines().length - lineIndex) <= 0) {
                                break;
                            }

                            components.add(var25.append(arg));
                            var25 = Component.empty();
                        }
                    } else {
                        components.add((Component)var25);
                    }

                    line = line.substring(beforeMatch.length() + match.length());
                }

                if (line.isEmpty()) {
                    lineIndex++;
                } else {
                    Component rightSide = PlayerDisplay.MINI_BUILDER.deserialize(line);
                    if (appendToLastComponent) {
                        components.set(components.size() - 1, components.getLast().append(rightSide));
                    } else {
                        components.add(rightSide);
                    }

                    lineIndex++;
                }
            }

            for (int i = 0; i < components.size() && i < 15; i++) {
                this.sidebar.setText(i, components.get(i));
            }

            super.update();
        }
    }
}
