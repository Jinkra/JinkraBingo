package io.github.steaf23.bingoreloaded.command;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.data.BingoStatData;
import io.github.steaf23.bingoreloaded.data.CustomKitData;
import io.github.steaf23.bingoreloaded.data.config.BingoConfigurationData;
import io.github.steaf23.bingoreloaded.data.config.BingoOptions;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.gameloop.GameManager;
import io.github.steaf23.bingoreloaded.gameloop.phase.BingoGame;
import io.github.steaf23.bingoreloaded.gameloop.phase.PregameLobby;
import io.github.steaf23.bingoreloaded.gui.inventory.TeamEditorMenu;
import io.github.steaf23.bingoreloaded.gui.inventory.TeamSelectionMenu;
import io.github.steaf23.bingoreloaded.gui.inventory.VoteMenu;
import io.github.steaf23.bingoreloaded.gui.inventory.creator.BingoCreatorMenu;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.BingoPlayer;
import io.github.steaf23.bingoreloaded.settings.CustomKit;
import io.github.steaf23.bingoreloaded.settings.PlayerKit;
import io.github.steaf23.bingoreloaded.slatt.SlattAbout;
import io.github.steaf23.bingoreloaded.slatt.SlattBroadcasters;
import io.github.steaf23.bingoreloaded.slatt.SlattConsoleMenu;
import io.github.steaf23.bingoreloaded.slatt.SlattLobby;
import io.github.steaf23.bingoreloaded.slatt.SlattRefereeMenu;
import io.github.steaf23.bingoreloaded.slatt.SlattReferees;
import io.github.steaf23.bingoreloaded.slatt.SlattRules;
import io.github.steaf23.bingoreloaded.slatt.SlattStandings;
import io.github.steaf23.bingoreloaded.slatt.SlattUi;
import io.github.steaf23.bingoreloaded.util.BingoPlayerSender;
import io.github.steaf23.playerdisplay.PlayerDisplay;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class BingoCommand implements TabExecutor {
    private final BingoConfigurationData config;
    private final GameManager gameManager;
    private final MenuBoard menuBoard;
    private final BingoReloaded plugin;

    public BingoCommand(BingoReloaded plugin, BingoConfigurationData config, GameManager gameManager, MenuBoard menuBoard) {
        this.plugin = plugin;
        this.config = config;
        this.gameManager = gameManager;
        this.menuBoard = menuBoard;
    }

    @Override
    public boolean onCommand(@NonNull CommandSender commandSender, @NonNull Command command, @NonNull String alias, String[] args) {
        if (!(commandSender instanceof Player player) || !player.hasPermission("bingo.player")) {
            return false;
        }

        if (args.length == 2 && args[0].equals("reload")) {
            if (!player.hasPermission("bingo.admin")) {
                return false;
            }

            return this.reloadCommand(args[1]);
        } else if (args.length < 1 || !args[0].equals("console")) {
            BingoSession session = this.gameManager.getSessionFromWorld(player.getWorld());
            if (session == null) {
                return false;
            } else if (args.length == 0) {
                this.openMain(player, session);
                return true;
            } else {
                String var7 = args[0];
                switch (var7) {
                    case "admin": {
                        if (!SlattReferees.canReferee(player)) {
                            player.sendMessage(SlattUi.text("只有 OP 和裁判成员能打开裁判面板。", SlattUi.BAD));
                            return true;
                        }

                        new SlattRefereeMenu(this.menuBoard, session).open(player);
                        break;
                    }
                    case "rules": {
                        SlattRules.open(player, SlattStandings.settings(session));
                        break;
                    }
                    case "join": {
                        TeamSelectionMenu.show(this.menuBoard, session, player);
                        break;
                    }
                    case "vote": {
                        if (!(session.phase() instanceof PregameLobby lobby)) {
                            return true;
                        }

                        if (!this.config.getOptionValue(BingoOptions.USE_VOTE_SYSTEM)
                            || this.config.getOptionValue(BingoOptions.VOTE_USING_COMMANDS_ONLY)
                            || this.config.getOptionValue(BingoOptions.VOTE_LIST).isEmpty()) {
                            BingoPlayerSender.sendMessage(Component.text("Voting is disabled!").color(NamedTextColor.RED), player);
                            return true;
                        }

                        VoteMenu menu = new VoteMenu(this.menuBoard, this.config.getOptionValue(BingoOptions.VOTE_LIST), lobby);
                        menu.open(player);
                        break;
                    }
                    case "leave":
                        BingoParticipant participantx = session.teamManager.getPlayerAsParticipant(player);
                        if (participantx != null) {
                            session.withdraw(participantx);
                            SlattLobby.send(player, SlattLobby.location(this.config));
                        }
                        break;
                    case "start":
                        if (SlattReferees.canReferee(player)) {
                            if (args.length > 1) {
                                int seed = toInt(args[1], 0);
                                session.settingsBuilder.cardSeed(seed);
                            }

                            session.startGame();
                            return true;
                        }
                        break;
                    case "end":
                        if (SlattReferees.canReferee(player)) {
                            session.endGame();
                        }
                        break;
                    case "wait":
                        if (SlattReferees.canReferee(player)) {
                            session.pauseAutomaticStart();
                            BingoPlayerSender.sendMessage(Component.text("Toggled automatic starting timer"), player);
                        }
                        break;
                    case "getcard":
                        if (session.isRunning()) {
                            if (session.teamManager.getPlayerAsParticipant(player) instanceof BingoPlayer bingoPlayer) {
                                ((BingoGame)session.phase()).giveCard(bingoPlayer);
                            }

                            return true;
                        }
                        break;
                    case "list":
                        BingoParticipant participant = session.teamManager.getPlayerAsParticipant(player);
                        if (participant != null) {
                            participant.showCard(null);
                            return true;
                        }
                        break;
                    case "back":
                        if (session.isRunning() && this.config.getOptionValue(BingoOptions.TELEPORT_AFTER_DEATH)) {
                            ((BingoGame)session.phase()).teleportPlayerAfterDeath(player);
                            return true;
                        }
                        break;
                    case "deathmatch":
                        if (!SlattReferees.canReferee(player)) {
                            return false;
                        }

                        if (!session.isRunning()) {
                            BingoMessage.NO_DEATHMATCH.sendToAudience(player, NamedTextColor.RED);
                            return false;
                        }

                        ((BingoGame)session.phase()).startDeathMatch(3);
                        return true;
                    case "creator":
                        if (player.hasPermission("bingo.manager")) {
                            BingoCreatorMenu creatorMenu = new BingoCreatorMenu(this.menuBoard);
                            creatorMenu.open(player);
                        }
                        break;
                    case "stats":
                        if (!this.config.getOptionValue(BingoOptions.SAVE_PLAYER_STATISTICS)) {
                            Component text = Component.text("Player statistics are not being tracked at this moment!").color(NamedTextColor.RED);
                            BingoPlayerSender.sendMessage(text, player);
                            return true;
                        }

                        BingoStatData statsData = new BingoStatData();
                        Component msg;
                        if (args.length > 1 && player.hasPermission("bingo.admin")) {
                            msg = statsData.getPlayerStatsFormatted(args[1]);
                        } else {
                            msg = statsData.getPlayerStatsFormatted(player.getUniqueId());
                        }

                        BingoPlayerSender.sendMessage(msg, player);
                        return true;
                    case "kit":
                        if (!player.hasPermission("bingo.manager")) {
                            return false;
                        }

                        if (args.length <= 2) {
                            return false;
                        }

                        switch (args[1]) {
                            case "item":
                                this.givePlayerBingoItem(player, args[2]);
                                return true;
                            case "add":
                                if (args.length < 4) {
                                    BingoPlayerSender.sendMessage(
                                        Component.text("Please specify a kit name for slot " + args[2]).color(NamedTextColor.RED), player
                                    );
                                    return false;
                                }

                                this.addPlayerKit(args[2], Arrays.stream(args).collect(Collectors.toList()).subList(3, args.length), player);
                                return true;
                            case "remove":
                                this.removePlayerKit(args[2], player);
                                return true;
                            default:
                                return true;
                        }
                    case "teamedit":
                        if (!player.hasPermission("bingo.manager")) {
                            return false;
                        }

                        new TeamEditorMenu(this.menuBoard).open(player);
                        break;
                    case "teams":
                        if (!SlattReferees.canReferee(player)) {
                            return false;
                        }

                        BingoPlayerSender.sendMessage(Component.text("Here are all the teams with at least 1 player:"), player);
                        session.teamManager
                            .getActiveTeams()
                            .getTeams()
                            .forEach(
                                team -> {
                                    if (!team.getMembers().isEmpty()) {
                                        player.sendMessage(
                                            ((TextComponent)Component.text(" - ").append(team.getColoredName()))
                                                .append(
                                                    Component.text(": ")
                                                        .append(
                                                            Component.join(
                                                                JoinConfiguration.separator(Component.text(", ")),
                                                                team.getMembers().stream().map(BingoParticipant::getDisplayName).toList()
                                                            )
                                                        )
                                                )
                                        );
                                    }
                                }
                            );
                    case "hologram":
                        break;
                    case "about":
                        SlattAbout.send(player, session);
                        break;
                    default:
                        if (player.hasPermission("bingo.admin")) {
                            BingoMessage.COMMAND_USAGE
                                .sendToAudience(
                                    player,
                                    NamedTextColor.RED,
                                    Component.text(
                                        "/bingo [admin | rules | getcard | stats | start | end | join | vote | back | leave | deathmatch | creator | teams | kit | wait | teamedit | console | about]"
                                    )
                                );
                        } else {
                            BingoMessage.COMMAND_USAGE
                                .sendToAudience(player, NamedTextColor.RED, Component.text("/bingo [" + String.join(" | ", playerCommands(player)) + "]"));
                        }
                }

                return true;
            }
        } else if (!SlattBroadcasters.canBroadcast(player)) {
            player.sendMessage(SlattUi.text("只有 OP、裁判成员和直播成员能打开直播控制台。", SlattUi.BAD));
            return true;
        } else {
            BingoSession consoleSession = this.gameManager.getSessionFromWorld(player.getWorld());
            new SlattConsoleMenu(this.menuBoard, consoleSession).open(player);
            return true;
        }
    }

    /** /bingo：准备阶段选队，对局中看自己队伍的任务卡，直播成员打开控制台。 */
    private void openMain(Player player, BingoSession session) {
        if (SlattBroadcasters.isBroadcaster(player.getUniqueId())) {
            new SlattConsoleMenu(this.menuBoard, session).open(player);
        } else if (session.phase() instanceof PregameLobby) {
            TeamSelectionMenu.show(this.menuBoard, session, player);
        } else if (session.teamManager.getPlayerAsParticipant(player) instanceof BingoParticipant participant) {
            participant.showCard(session.phase() instanceof BingoGame game ? game.getDeathMatchTask() : null);
        } else {
            player.sendMessage(SlattUi.text("你没有参加这一局，等下一局开始前再选队。", SlattUi.MUTED));
        }
    }

    public void addPlayerKit(String slot, List<String> kitNameParts, Player commandSender) {
        PlayerKit kit = switch (slot) {
            case "1" -> PlayerKit.CUSTOM_1;
            case "2" -> PlayerKit.CUSTOM_2;
            case "3" -> PlayerKit.CUSTOM_3;
            case "4" -> PlayerKit.CUSTOM_4;
            case "5" -> PlayerKit.CUSTOM_5;
            default -> {
                BingoPlayerSender.sendMessage(
                    Component.text("Invalid slot, please a slot from 1 through 5 to save this kit in").color(NamedTextColor.RED), commandSender
                );
                yield null;
            }
        };
        if (kit != null) {
            StringBuilder kitName = new StringBuilder();

            for (int i = 0; i < kitNameParts.size() - 1; i++) {
                kitName.append(kitNameParts.get(i)).append(" ");
            }

            kitName.append(kitNameParts.getLast());
            CustomKitData data = new CustomKitData();
            if (!data.assignCustomKit(PlayerDisplay.MINI_BUILDER.deserialize(kitName.toString()), kit, commandSender)) {
                Component message = PlayerDisplay.MINI_BUILDER
                    .deserialize("<red>Cannot add custom kit " + kitName + " to slot " + slot + ", this slot already contains kit ")
                    .append(data.getCustomKit(kit).name())
                    .append((Component)Component.text(". Remove it first!"));
                BingoPlayerSender.sendMessage(message, commandSender);
            } else {
                Component message = PlayerDisplay.MINI_BUILDER
                    .deserialize("<green>Created custom kit " + kitName + " in slot " + slot + " from your inventory");
                BingoPlayerSender.sendMessage(message, commandSender);
            }
        }
    }

    public void removePlayerKit(String slot, Player commandSender) {
        PlayerKit kit = switch (slot) {
            case "1" -> PlayerKit.CUSTOM_1;
            case "2" -> PlayerKit.CUSTOM_2;
            case "3" -> PlayerKit.CUSTOM_3;
            case "4" -> PlayerKit.CUSTOM_4;
            case "5" -> PlayerKit.CUSTOM_5;
            default -> {
                BingoPlayerSender.sendMessage(
                    Component.text("Invalid slot, please a slot from 1 through 5 to save this kit in").color(NamedTextColor.RED), commandSender
                );
                yield null;
            }
        };
        if (kit != null) {
            CustomKitData data = new CustomKitData();
            CustomKit customKit = data.getCustomKit(kit);
            if (customKit == null) {
                Component message = PlayerDisplay.MINI_BUILDER
                    .deserialize("<red>Cannot remove kit from slot " + slot + " because no custom kit is assigned to this slot");
                BingoPlayerSender.sendMessage(message, commandSender);
            } else {
                data.removeCustomKit(kit);
                Component message = PlayerDisplay.MINI_BUILDER
                    .deserialize("<green>Removed custom kit " + PlayerDisplay.MINI_BUILDER.serialize(customKit.name()) + " from slot " + slot);
                BingoPlayerSender.sendMessage(message, commandSender);
            }
        }
    }

    public void givePlayerBingoItem(Player player, String itemName) {
        if (itemName.equals("wand")) {
            player.getInventory().addItem(new ItemStack[]{PlayerKit.WAND_ITEM.buildItem()});
        } else if (itemName.equals("card")) {
            player.getInventory().addItem(new ItemStack[]{PlayerKit.CARD_ITEM.buildItem()});
        }
    }

    public static int toInt(String in, int defaultValue) {
        try {
            return Integer.parseInt(in);
        } catch (NumberFormatException var3) {
            return defaultValue;
        }
    }

    /** 普通玩家能用的子命令，直播成员和裁判成员多几个。 */
    private static List<String> playerCommands(Player player) {
        List<String> commands = new ArrayList<>(List.of("rules", "join", "vote", "getcard", "back", "leave", "stats", "about"));
        if (SlattBroadcasters.canBroadcast(player)) {
            commands.add("console");
        }

        if (SlattReferees.canReferee(player)) {
            commands.addAll(List.of("admin", "start", "end", "wait", "deathmatch", "teams"));
        }

        return commands;
    }

    @Nullable
    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (sender instanceof Player player && !player.hasPermission("bingo.admin")) {
            if (args.length == 1) {
                return playerCommands(player);
            }

            return List.of();
        }

        if (args.length <= 1) {
            return List.of(
                "admin",
                "rules",
                "join",
                "vote",
                "getcard",
                "back",
                "leave",
                "stats",
                "start",
                "end",
                "wait",
                "kit",
                "deathmatch",
                "creator",
                "teams",
                "teamedit",
                "console",
                "about",
                "reload"
            );
        } else {
            if (args[0].equals("kit")) {
                if (args.length == 2) {
                    return List.of("add", "remove", "item");
                }

                if (args.length == 3) {
                    String var6 = args[1];
                    switch (var6) {
                        case "add":
                        case "remove":
                            return List.of("1", "2", "3", "4", "5");
                        case "item":
                            return List.of("wand", "card");
                    }
                }
            } else if (args[0].equals("reload")) {
                return List.of("all", "config", "worlds", "placeholders", "scoreboards", "data", "languages");
            }

            return List.of();
        }
    }

    public boolean reloadCommand(String reloadOption) {
        switch (reloadOption) {
            case "all":
                this.reloadAll();
                break;
            case "config":
                this.reloadConfig();
                break;
            case "worlds":
                this.reloadWorlds();
                break;
            case "placeholders":
                this.reloadPlaceholders();
                break;
            case "scoreboards":
                this.reloadScoreboards();
                break;
            case "data":
                this.reloadData();
                break;
            case "languages":
                this.reloadLanguages();
                break;
            default:
                ConsoleMessenger.error("Cannot reload '" + reloadOption + "', invalid option");
                return false;
        }

        ConsoleMessenger.log("Reloading " + reloadOption);
        return true;
    }

    public void reloadAll() {
        this.reloadConfig();
        this.reloadWorlds();
        this.reloadPlaceholders();
        this.reloadScoreboards();
        this.reloadData();
        this.reloadLanguages();
    }

    public void reloadConfig() {
    }

    public void reloadWorlds() {
    }

    public void reloadPlaceholders() {
        this.plugin.reloadPlaceholders();
    }

    public void reloadScoreboards() {
        this.plugin.reloadScoreboards();
    }

    public void reloadData() {
        this.plugin.reloadData();
    }

    public void reloadLanguages() {
        this.plugin.reloadLanguages();
    }
}
