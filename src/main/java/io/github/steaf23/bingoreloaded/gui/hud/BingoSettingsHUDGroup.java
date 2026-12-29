package io.github.steaf23.bingoreloaded.gui.hud;

import io.github.steaf23.bingoreloaded.slatt.SlattBroadcasters;
import io.github.steaf23.bingoreloaded.slatt.SlattRules;
import io.github.steaf23.bingoreloaded.slatt.SlattTeams;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.data.TeamData;
import net.kyori.adventure.text.format.TextColor;
import java.util.Comparator;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import io.github.steaf23.bingoreloaded.slatt.SlattStandings;
import io.github.steaf23.bingoreloaded.slatt.SlattUi;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.data.ScoreboardData;
import io.github.steaf23.bingoreloaded.data.config.BingoConfigurationData;
import io.github.steaf23.bingoreloaded.data.config.BingoOptions;
import io.github.steaf23.bingoreloaded.gui.inventory.EffectOptionFlags;
import io.github.steaf23.bingoreloaded.settings.BingoSettings;
import io.github.steaf23.playerdisplay.scoreboard.HUDRegistry;
import io.github.steaf23.playerdisplay.scoreboard.PlayerHUD;
import io.github.steaf23.playerdisplay.scoreboard.PlayerHUDGroup;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import io.github.steaf23.bingoreloaded.player.team.TeamManager;

public class BingoSettingsHUDGroup extends PlayerHUDGroup {
    private final ScoreboardData.SidebarTemplate settingsBoardTemplate = new ScoreboardData().loadTemplate("lobby", this.registeredFields);

    private final BingoSession session;

    public BingoSettingsHUDGroup(HUDRegistry registry, BingoSession session) {
        super(registry);
        this.session = session;
        this.addSidebarArgument("divider", new Component[]{SlattUi.divider(34)});
        this.setStatus(Component.empty());
    }

    @Override
    protected PlayerHUD createHUDForPlayer(Player player) {
        return new TemplatedPlayerHUD(player, "Bingo Settings", this.settingsBoardTemplate) {
            @Override
            protected Map<String, Component[]> personalArguments(Player viewer) {
                return BingoSettingsHUDGroup.this.personalArguments(viewer);
            }
        };
    }

    public void setStatus(@NotNull Component status) {
        this.addSidebarArgument("status", new Component[]{status.colorIfAbsent(SlattUi.GOLD)});
        this.updateVisible();
    }

    @Override
    public void updateVisible() {
        TeamManager teams = this.session.teamManager;
        this.addSidebarArgument(
            "player_count",
            new Component[]{SlattUi.text(teams.getParticipantCount() + " / " + teams.getTotalParticipantCapacity(), SlattUi.TEXT).append(SlattUi.text(" 人", SlattUi.MUTED))}
        );
        super.updateVisible();
    }

    private int members(String teamId) {
        return this.session.teamManager.getActiveTeams().getById(teamId).map(team -> team.getMembers().size()).orElse(0);
    }

    /** 没人的队也列出来，队伍太多时只列有人的；自己那队标出来。 */
    private Component[] teamLines(@Nullable BingoTeam mine) {
        List<Component> lines = new ArrayList<>();
        int max = this.session.teamManager.getMaxTeamSize();
        Map<String, TeamData.TeamTemplate> joinable = this.session.teamManager.getJoinableTeams();
        joinable.entrySet()
            .stream()
            .sorted(Comparator.<Map.Entry<String, TeamData.TeamTemplate>>comparingInt(e -> SlattTeams.indexOf(e.getKey())).thenComparing(Map.Entry::getKey))
            .forEach(entry -> {
                int members = this.members(entry.getKey());
                if (members > 0 || joinable.size() <= 4) {
                    TextColor color = entry.getValue().color();
                    Component name = SlattUi.mark(color).append(SlattUi.text(" ", color)).append(entry.getValue().nameComponent().color(members > 0 ? SlattUi.TEXT : SlattUi.MUTED));
                    if (mine != null && mine.getIdentifier().equals(entry.getKey())) {
                        name = name.append(SlattUi.text("  你", SlattUi.GOLD));
                    }

                    lines.add(SlattUi.line(name, SlattUi.seats(color, members, max)));
                }
            });
        if (this.members("auto") > 0) {
            lines.add(SlattUi.line(SlattUi.text("▌ 等待分配", SlattUi.MUTED), SlattUi.text(this.members("auto") + " 人", SlattUi.TEXT)));
        }

        return lines.toArray(Component[]::new);
    }

    private Map<String, Component[]> personalArguments(Player player) {
        BingoParticipant participant = this.session.teamManager.getPlayerAsParticipant(player);
        BingoTeam team = participant == null ? null : participant.getTeam();
        Component text;
        if (SlattBroadcasters.isBroadcaster(player.getUniqueId())) {
            text = SlattUi.text("直播成员，不参赛", SlattUi.GOLD);
        } else if (team == null) {
            text = SlattUi.line(SlattUi.text("你还没参加", SlattUi.MUTED), SlattUi.text("/bingo", SlattUi.GOLD));
        } else if (team.getIdentifier().equals("auto")) {
            text = SlattUi.text("右键旗帜或输入/bingo选择队伍", SlattUi.GOLD);
        } else {
            text = SlattUi.line(SlattUi.text("✔ 已就绪", SlattUi.GOOD), SlattUi.text("等待开局", SlattUi.MUTED));
        }

        return Map.of("my_team", new Component[]{text}, "teams", this.teamLines(team));
    }

    public void updateSettings(@NotNull BingoSettings settings, BingoConfigurationData config) {
        this.addSidebarArgument("gamemode", new Component[]{settings.mode().asComponent()});
        this.addSidebarArgument("mode", new Component[]{SlattUi.text(SlattRules.modeName(settings), SlattUi.TEXT)});
        this.addSidebarArgument("card_size", new Component[]{SlattUi.text(settings.size().size + "×" + settings.size().size, SlattUi.TEXT)});
        this.addSidebarArgument("kit", new Component[]{SlattUi.text(SlattRules.plain(settings.kit().getDisplayName()), SlattUi.TEXT)});
        this.addSidebarArgument(
            "team_size",
            new Component[]{
                (Component)(config.getOptionValue(BingoOptions.SINGLE_PLAYER_TEAMS)
                    ? Component.text("1").color(NamedTextColor.AQUA)
                    : Component.text(Integer.toString(settings.maxTeamSize())))
            }
        );
        this.addSidebarArgument(
            "duration",
            new Component[]{
                (Component)(settings.useCountdown()
                    ? SlattUi.text(settings.countdownDuration() + " 分钟", SlattUi.TEXT)
                    : SlattUi.text("不限时", SlattUi.TEXT))
            }
        );
        this.addSidebarArgument(
            "effect_count",
            new Component[]{settings.effects().isEmpty() ? SlattUi.none("无") : SlattUi.text(settings.effects().size() + " 项", SlattUi.TEXT)}
        );
        // 没有效果时是空行，这样最多正好 15 行
        this.addSidebarArgument(
            "effect_line",
            settings.effects().isEmpty()
                ? new Component[]{Component.space()}
                : new Component[]{SlattUi.line(SlattUi.text("效果", SlattUi.MUTED), SlattUi.text(settings.effects().size() + " 项", SlattUi.TEXT))}
        );
        this.addSidebarArgument("effects", EffectOptionFlags.effectsToText(settings.effects()));
        this.addSidebarArgument("seed", new Component[]{Component.text(settings.seed())});
        this.addSidebarArgument(
            "goal", new Component[]{SlattUi.text(SlattRules.goal(settings), SlattUi.GOLD)}
        );
        this.addSidebarArgument(
            "expire_hotswap",
            new Component[]{settings.expireHotswapTasks() ? Component.text("✔").color(NamedTextColor.GREEN) : Component.text("✕").color(NamedTextColor.RED)}
        );
        this.addSidebarArgument(
            "separate_cards",
            new Component[]{settings.differentCardPerTeam() ? Component.text("✔").color(NamedTextColor.GREEN) : Component.text("✕").color(NamedTextColor.RED)}
        );
        this.updateVisible();
    }
}
