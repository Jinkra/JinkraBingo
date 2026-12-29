package io.github.steaf23.bingoreloaded.command;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.cards.CardSize;
import io.github.steaf23.bingoreloaded.command.core.DeferredCommand;
import io.github.steaf23.bingoreloaded.command.core.SubCommand;
import io.github.steaf23.bingoreloaded.data.BingoCardData;
import io.github.steaf23.bingoreloaded.data.BingoSettingsData;
import io.github.steaf23.bingoreloaded.data.PlayerSerializationData;
import io.github.steaf23.bingoreloaded.data.config.BingoConfigurationData;
import io.github.steaf23.bingoreloaded.data.config.BingoOptions;
import io.github.steaf23.bingoreloaded.data.core.helper.SerializablePlayer;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.gameloop.GameManager;
import io.github.steaf23.bingoreloaded.gameloop.phase.PregameLobby;
import io.github.steaf23.bingoreloaded.gui.inventory.EffectOptionFlags;
import io.github.steaf23.bingoreloaded.player.BingoParticipant;
import io.github.steaf23.bingoreloaded.player.BingoPlayer;
import io.github.steaf23.bingoreloaded.settings.BingoGamemode;
import io.github.steaf23.bingoreloaded.settings.BingoSettings;
import io.github.steaf23.bingoreloaded.settings.BingoSettingsBuilder;
import io.github.steaf23.bingoreloaded.settings.PlayerKit;
import io.github.steaf23.playerdisplay.PlayerDisplay;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.generator.WorldInfo;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class AutoBingoCommand implements TabExecutor {
    private final GameManager manager;
    private final SubCommand command;
    private CommandSender currentSender;

    public AutoBingoCommand(GameManager manager) {
        this.manager = manager;
        this.command = new DeferredCommand("autobingo", "world").addTabCompletion(args -> manager.getSessionNames().stream().toList());
        this.command.addSubCommand(new SubCommand("create", args -> this.create(args[0])));
        this.command.addSubCommand(new SubCommand("destroy", args -> this.destroy(args[0])));
        this.command.addSubCommand(new SubCommand("start", args -> this.start(args[0])));
        this.command
            .addSubCommand(
                new SubCommand("kit", args -> {
                        BingoSettingsBuilder settings = this.getSettingsBuilder(args[0]);
                        if (settings == null) {
                            this.sendFailed("Invalid world/ session name: " + args[0], args[0]);
                            return false;
                        } else {
                            return this.setKit(settings, args[0], Arrays.copyOfRange(args, 1, args.length));
                        }
                    })
                    .addTabCompletion(
                        args -> List.of("hardcore", "normal", "overpowered", "reloaded", "custom_1", "custom_2", "custom_3", "custom_4", "custom_5")
                    )
                    .addUsage("<kit_name>")
            );
        this.command.addSubCommand(new SubCommand("effects", args -> {
            BingoSettingsBuilder settings = this.getSettingsBuilder(args[0]);
            if (settings == null) {
                this.sendFailed("Invalid world/ session name: " + args[0], args[0]);
                return false;
            } else {
                return this.setEffect(settings, args[0], Arrays.copyOfRange(args, 1, args.length));
            }
        }).addUsage("<effect_name> [true | false]").addTabCompletion(args -> {
            if (args.length <= 2) {
                List<String> effects = Arrays.stream(EffectOptionFlags.values()).map(v -> v.toString().toLowerCase()).collect(Collectors.toList());
                effects.add("none");
                effects.add("all");
                return effects;
            } else {
                return args.length == 3 && !args[0].equals("none") && !args[0].equals("all") ? List.of("true", "false") : List.of();
            }
        }));
        this.command.addSubCommand(new SubCommand("card", args -> {
            BingoSettingsBuilder settings = this.getSettingsBuilder(args[0]);
            if (settings == null) {
                this.sendFailed("Invalid world/ session name: " + args[0], args[0]);
                return false;
            } else {
                return this.setCard(settings, args[0], Arrays.copyOfRange(args, 1, args.length));
            }
        }).addUsage("<card_name>"));
        this.command.addSubCommand(new SubCommand("countdown", args -> {
            BingoSettingsBuilder settings = this.getSettingsBuilder(args[0]);
            if (settings == null) {
                this.sendFailed("Invalid world/ session name: " + args[0], args[0]);
                return false;
            } else {
                return this.setCountdown(settings, args[0], Arrays.copyOfRange(args, 1, args.length));
            }
        }).addUsage("<type>").addTabCompletion(args -> args.length == 2 ? List.of("disabled", "duration", "time_limit") : List.of()));
        this.command.addSubCommand(new SubCommand("duration", args -> {
            BingoSettingsBuilder settings = this.getSettingsBuilder(args[0]);
            if (settings == null) {
                this.sendFailed("Invalid world/ session name: " + args[0], args[0]);
                return false;
            } else {
                return this.setDuration(settings, args[0], Arrays.copyOfRange(args, 1, args.length));
            }
        }).addUsage("<duration_minutes>"));
        this.command.addSubCommand(new SubCommand("team", args -> {
            BingoSettingsBuilder settings = this.getSettingsBuilder(args[0]);
            if (settings == null) {
                this.sendFailed("Invalid world/ session name: " + args[0], args[0]);
                return false;
            } else {
                return this.setPlayerTeam(args[0], Arrays.copyOfRange(args, 1, args.length));
            }
        }).addUsage("<player_name> <team_name>").addTabCompletion(args -> args.length != 2 && args.length != 3 ? List.of() : List.of("")));
        this.command.addSubCommand(new SubCommand("winscore", args -> {
            BingoSettingsBuilder settings = this.getSettingsBuilder(args[0]);
            if (settings == null) {
                this.sendFailed("Invalid world/ session name: " + args[0], args[0]);
                return false;
            } else {
                return this.setWinScore(settings, args[0], Arrays.copyOfRange(args, 1, args.length));
            }
        }).addUsage("<score>"));
        this.command.addSubCommand(new SubCommand("linegoal", args -> {
            BingoSettingsBuilder settings = this.getSettingsBuilder(args[0]);
            if (settings == null) {
                this.sendFailed("Invalid world/ session name: " + args[0], args[0]);
                return false;
            } else if (args.length < 2 || !args[1].matches("[1-9]|1[0-2]")) {
                this.sendFailed("连线数要填 1 到 12 的整数", args[0]);
                return false;
            } else {
                settings.lineGoal(Integer.parseInt(args[1]));
                this.sendSuccess("连线数已设为 " + args[1], args[0]);
                return true;
            }
        }).addUsage("<lines>"));
        this.command.addSubCommand(new SubCommand("teamsize", args -> {
            BingoSettingsBuilder settings = this.getSettingsBuilder(args[0]);
            if (settings == null) {
                this.sendFailed("Invalid world/ session name: " + args[0], args[0]);
                return false;
            } else {
                return this.setTeamSize(settings, args[0], Arrays.copyOfRange(args, 1, args.length));
            }
        }).addUsage("<size>"));
        this.command.addSubCommand(new SubCommand("gamemode", args -> {
            BingoSettingsBuilder settings = this.getSettingsBuilder(args[0]);
            if (settings == null) {
                this.sendFailed("Invalid world/ session name: " + args[0], args[0]);
                return false;
            } else {
                return this.setGamemode(settings, args[0], Arrays.copyOfRange(args, 1, args.length));
            }
        }).addUsage("<regular | line | lockout | complete | hotswap> [3 | 5]").addTabCompletion(args -> {
            return switch (args.length) {
                case 2 -> List.of("regular", "line", "lockout", "complete", "hotswap");
                case 3 -> List.of("3", "5");
                default -> List.of();
            };
        }));
        this.command.addSubCommand(new SubCommand("hotswap_goal", args -> {
            BingoSettingsBuilder settings = this.getSettingsBuilder(args[0]);
            if (settings == null) {
                this.sendFailed("Invalid world/ session name: " + args[0], args[0]);
                return false;
            } else {
                return this.setHotswapGoal(settings, args[0], Arrays.copyOfRange(args, 1, args.length));
            }
        })).addUsage("<win_goal>");
        this.command.addSubCommand(new SubCommand("hotswap_expire", args -> {
            BingoSettingsBuilder settings = this.getSettingsBuilder(args[0]);
            if (settings == null) {
                this.sendFailed("Invalid world/ session name: " + args[0], args[0]);
                return false;
            } else {
                return this.setHotswapExpire(settings, args[0], Arrays.copyOfRange(args, 1, args.length));
            }
        }).addUsage("<true | false>").addTabCompletion(args -> args.length == 2 ? List.of("true", "false") : List.of()));
        this.command.addSubCommand(new SubCommand("complete_goal", args -> {
            BingoSettingsBuilder settings = this.getSettingsBuilder(args[0]);
            if (settings == null) {
                this.sendFailed("Invalid world/ session name: " + args[0], args[0]);
                return false;
            } else {
                return this.setCompleteGoal(settings, args[0], Arrays.copyOfRange(args, 1, args.length));
            }
        })).addUsage("<win_goal>");
        this.command.addSubCommand(new SubCommand("separate_cards", args -> {
            BingoSettingsBuilder settings = this.getSettingsBuilder(args[0]);
            if (settings == null) {
                this.sendFailed("Invalid world/ session name: " + args[0], args[0]);
                return false;
            } else {
                return this.setDifferentCardPerTeam(settings, args[0], Arrays.copyOfRange(args, 1, args.length));
            }
        }).addUsage("<true | false>").addTabCompletion(args -> args.length == 2 ? List.of("true", "false") : List.of()));
        this.command.addSubCommand(new SubCommand("end", args -> this.end(args[0])));
        this.command.addSubCommand(new SubCommand("preset", args -> {
            BingoSettingsBuilder settings = this.getSettingsBuilder(args[0]);
            if (settings == null) {
                this.sendFailed("Invalid world/ session name: " + args[0], args[0]);
                return false;
            } else {
                return this.preset(settings, args[0], Arrays.copyOfRange(args, 1, args.length));
            }
        }).addUsage("<save | load | remove | default> <preset_name>").addTabCompletion(args -> {
            BingoSettingsData settingsData = new BingoSettingsData();

            return (List<String>)(switch (args.length) {
                case 2 -> List.of("save", "load", "remove", "default");
                case 3 -> new ArrayList(settingsData.getPresetNames());
                default -> List.of();
            });
        }));
        this.command
            .addSubCommand(
                new SubCommand("addplayer", this::addPlayerToSession).addUsage("<player_name>").addTabCompletion(args -> args.length == 2 ? null : List.of())
            );
        this.command
            .addSubCommand(new SubCommand("kickplayer", this::removePlayerFromSession).addUsage("<player_name> <target_world_name>").addTabCompletion(args -> {
                if (args.length == 2) {
                    return null;
                } else {
                    return args.length == 3 ? Bukkit.getWorlds().stream().map(WorldInfo::getName).toList() : List.of();
                }
            }));
        this.command
            .addSubCommand(
                new SubCommand("kickplayers", this::removeAllPlayersFromSession)
                    .addUsage("<target_world_name>")
                    .addTabCompletion(args -> args.length == 2 ? Bukkit.getWorlds().stream().map(w -> w.getName()).toList() : List.of())
            );
        this.command.addSubCommand(new SubCommand("vote", this::voteForPlayer).addUsage("<player_name> <vote_category> <vote_for>").addTabCompletion(args -> {
            BingoConfigurationData.VoteList voteList = manager.getGameConfig().getOptionValue(BingoOptions.VOTE_LIST);
            if (args.length <= 2) {
                return null;
            } else if (args.length == 3) {
                return List.of("kits", "gamemodes", "cards", "cardsizes");
            } else if (args.length == 4) {
                String var3 = args[2];

                return switch (var3) {
                    case "kits" -> voteList.kits();
                    case "gamemodes" -> voteList.gamemodes();
                    case "cards" -> voteList.cards();
                    case "cardsizes" -> voteList.cardSizes();
                    default -> List.of();
                };
            } else {
                return List.of();
            }
        }));
        this.command
            .addSubCommand(new SubCommand("playerdata", this::playerDataCommand).addUsage("<save | load | remove> <player_name>").addTabCompletion(args -> {
                if (args.length <= 2) {
                    return List.of("save", "load", "remove");
                } else {
                    return args.length == 3 ? null : List.of();
                }
            }));
    }

    @Override
    public boolean onCommand(@NonNull CommandSender commandSender, @NonNull Command autobingoCommand, @NonNull String alias, String[] args) {
        if (commandSender instanceof Player p && !p.hasPermission("bingo.admin")) {
            return false;
        }

        this.currentSender = commandSender;
        if (!this.command.execute(args)) {
            commandSender.sendMessage(PlayerDisplay.MINI_BUILDER.deserialize("<dark_gray> - <red>Usage: " + this.command.usage(args)));
        }

        return true;
    }

    private BingoSettingsBuilder getSettingsBuilder(String sessionName) {
        BingoSession session = this.manager.getSession(sessionName);
        return session == null ? null : session.settingsBuilder;
    }

    public boolean create(String worldName) {
        if (this.manager.createSession(worldName)) {
            this.sendSuccess("Connected Bingo Reloaded to this world!", worldName);
            return true;
        } else {
            this.sendFailed("Could not create session, see console for details.", worldName);
            return false;
        }
    }

    public boolean destroy(String worldName) {
        if (this.manager.destroySession(worldName)) {
            this.sendSuccess("Disconnected Bingo Reloaded from this world!", worldName);
            return true;
        } else {
            this.sendFailed("Could not destroy session, see console for details.", worldName);
            return false;
        }
    }

    public boolean start(String worldName) {
        if (this.manager.startGame(worldName)) {
            this.sendSuccess("The game has started!", worldName);
            return true;
        } else {
            this.sendFailed("Could not start game, see console for details.", worldName);
            return false;
        }
    }

    public boolean setKit(BingoSettingsBuilder settings, String worldName, String[] extraArguments) {
        if (extraArguments.length != 1) {
            this.sendFailed("Expected 3 arguments!", worldName);
            return false;
        } else {
            PlayerKit kit = PlayerKit.fromConfig(extraArguments[0]);
            if (!kit.isValid()) {
                this.sendFailed(
                    "Cannot set kit to " + kit.getDisplayName() + ". This custom kit is not defined. To create custom kits first, use /bingo kit.", worldName
                );
                return false;
            } else {
                settings.kit(kit);
                this.sendSuccess("Kit set to " + kit.getDisplayName(), worldName);
                return true;
            }
        }
    }

    public boolean setEffect(BingoSettingsBuilder settings, String worldName, String[] extraArguments) {
        if (extraArguments.length == 0) {
            this.sendFailed("Expected at least 3 arguments!", worldName);
            return false;
        } else {
            String effect = extraArguments[0];
            boolean enable = extraArguments.length == 1 || !extraArguments[1].equals("false");
            if (effect.equals("all")) {
                settings.effects(EnumSet.allOf(EffectOptionFlags.class));
                this.sendSuccess("Updated active effects to " + EnumSet.<EffectOptionFlags>allOf(EffectOptionFlags.class), worldName);
                return true;
            } else if (effect.equals("none")) {
                settings.effects(EnumSet.noneOf(EffectOptionFlags.class));
                this.sendSuccess("Updated active effects to " + EnumSet.<EffectOptionFlags>noneOf(EffectOptionFlags.class), worldName);
                return true;
            } else {
                try {
                    settings.toggleEffect(EffectOptionFlags.valueOf(effect.toUpperCase()), enable);
                    this.sendSuccess("Updated active effects to " + settings.view().effects(), worldName);
                    return true;
                } catch (IllegalArgumentException var7) {
                    this.sendFailed("Invalid effect: " + effect, worldName);
                    return false;
                }
            }
        }
    }

    public boolean setCard(BingoSettingsBuilder settings, String worldName, String[] extraArguments) {
        if (extraArguments.length == 0) {
            this.sendFailed("Expected at least 3 arguments!", worldName);
            return false;
        } else {
            String cardName = extraArguments[0];
            int seed = extraArguments.length > 1 ? BingoCommand.toInt(extraArguments[1], 0) : 0;
            BingoCardData cardsData = new BingoCardData();
            if (cardsData.getCardNames().contains(cardName)) {
                settings.card(cardName).cardSeed(seed);
                this.sendSuccess("Playing card set to " + cardName + " with" + (seed == 0 ? " no seed" : " seed " + seed), worldName);
                return true;
            } else {
                this.sendFailed("No card named '" + cardName + "' was found!", worldName);
                return false;
            }
        }
    }

    public boolean setCountdown(BingoSettingsBuilder settings, String worldName, String[] extraArguments) {
        if (extraArguments.length != 1) {
            this.sendFailed("Expected 3 arguments!", worldName);
            return false;
        } else {
            String var4 = extraArguments[0];
            switch (var4) {
                case "true":
                case "duration":
                    settings.countdownType(BingoSettings.CountdownType.DURATION);
                    break;
                case "false":
                case "disabled":
                    settings.countdownType(BingoSettings.CountdownType.DISABLED);
                    break;
                case "time_limit":
                    settings.countdownType(BingoSettings.CountdownType.TIME_LIMIT);
                    break;
                default:
                    this.sendFailed("Invalid countdown type '" + extraArguments[0] + "'", worldName);
                    return false;
            }

            this.sendSuccess("Set countdown type to " + extraArguments[0], worldName);
            return true;
        }
    }

    public boolean setDuration(BingoSettingsBuilder settings, String worldName, String[] extraArguments) {
        if (extraArguments.length != 1) {
            this.sendFailed("Expected 3 arguments!", worldName);
            return false;
        } else {
            int gameDuration = BingoCommand.toInt(extraArguments[0], 0);
            if (gameDuration > 0) {
                settings.countdownGameDuration(gameDuration);
                this.sendSuccess("Set game duration for countdown mode to " + gameDuration, worldName);
                return true;
            } else {
                this.sendFailed("Cannot set duration to " + gameDuration, worldName);
                return false;
            }
        }
    }

    public boolean setPlayerTeam(String sessionName, String[] extraArguments) {
        if (extraArguments.length != 2) {
            this.sendFailed("Expected 4 arguments!", sessionName);
            return false;
        } else if (this.manager.getSession(sessionName) == null) {
            this.sendFailed("Cannot add player to team, world '" + sessionName + "' is not a bingo world!", sessionName);
            return false;
        } else {
            BingoSession session = this.manager.getSession(sessionName);
            String playerName = extraArguments[0];
            String teamName = extraArguments[1];
            Player player = Bukkit.getPlayer(playerName);
            if (player == null) {
                this.sendFailed("Cannot add " + playerName + " to team, player does not exist/ is not online!", sessionName);
                return false;
            } else if (teamName.equalsIgnoreCase("none")) {
                BingoParticipant participant = session.teamManager.getPlayerAsParticipant(player);
                if (participant == null) {
                    this.sendFailed(playerName + " did not join any teams!", sessionName);
                    return false;
                } else {
                    session.teamManager.removeMemberFromTeam(participant);
                    this.sendSuccess("Player " + playerName + " removed from all teams", sessionName);
                    return true;
                }
            } else {
                BingoParticipant participant = session.teamManager.getPlayerAsParticipant(player);
                if (participant == null) {
                    participant = new BingoPlayer(player, session);
                }

                if (!session.teamManager.addMemberToTeam(participant, teamName)) {
                    this.sendFailed("Player " + playerName + " could not be added to team " + teamName, sessionName);
                    return false;
                } else {
                    this.sendSuccess("Player " + playerName + " added to team " + teamName, sessionName);
                    return true;
                }
            }
        }
    }

    public boolean setTeamSize(BingoSettingsBuilder settings, String worldName, String[] extraArguments) {
        if (extraArguments.length != 1) {
            this.sendFailed("Expected 3 arguments!", worldName);
            return false;
        } else {
            int teamSize = Math.min(64, Math.max(1, BingoCommand.toInt(extraArguments[0], 1)));
            settings.maxTeamSize(teamSize);
            this.sendSuccess("Set maximum team size to " + teamSize + " players", worldName);
            return true;
        }
    }

    public boolean setGamemode(BingoSettingsBuilder settings, String worldName, String[] extraArguments) {
        if (extraArguments.length == 0) {
            this.sendFailed("Expected at least 3 arguments!", worldName);
            return false;
        } else {
            BingoGamemode mode = BingoGamemode.fromDataString(extraArguments[0], true);
            if (mode == null) {
                this.sendFailed("Unknown gamemode '" + extraArguments[0] + "'", worldName);
                return false;
            } else {
                settings.mode(mode);
                if (extraArguments.length == 2 && extraArguments[1].equals("3")) {
                    settings.cardSize(CardSize.X3);
                } else {
                    settings.cardSize(CardSize.X5);
                }

                BingoSettings view = settings.view();
                this.sendSuccess("Set gamemode to " + view.mode() + " " + view.size().size + "x" + view.size().size, worldName);
                return true;
            }
        }
    }

    public boolean setWinScore(BingoSettingsBuilder settings, String worldName, String[] extraArguments) {
        if (extraArguments.length == 0 || !extraArguments[0].matches("[1-9]\\d{0,2}")) {
            this.sendFailed("目标分数要填 1 到 999 的整数", worldName);
            return false;
        }

        settings.winScore(Integer.parseInt(extraArguments[0]));
        this.sendSuccess("目标分数已设为 " + extraArguments[0], worldName);
        return true;
    }

    public boolean setHotswapGoal(BingoSettingsBuilder settings, String worldName, String[] extraArguments) {
        if (extraArguments.length == 0) {
            this.sendFailed("Expected at least 3 arguments!", worldName);
            return false;
        } else {
            int goal = 10;

            try {
                goal = Integer.parseInt(extraArguments[0]);
            } catch (NumberFormatException var6) {
                this.sendFailed("Invalid win goal amount '" + extraArguments[0] + "'", worldName);
                return false;
            }

            settings.hotswapGoal(goal);
            this.sendSuccess("Set hotswap goal to " + goal, worldName);
            return true;
        }
    }

    public boolean setHotswapExpire(BingoSettingsBuilder settings, String worldName, String[] extraArguments) {
        if (extraArguments.length != 1) {
            this.sendFailed("Expected 3 arguments!", worldName);
            return false;
        } else {
            boolean value = extraArguments[0].equals("true");
            settings.expireHotswapTasks(value);
            this.sendSuccess((value ? "Enabled" : "Disabled") + " hotswap task expiration", worldName);
            return true;
        }
    }

    public boolean setCompleteGoal(BingoSettingsBuilder settings, String worldName, String[] extraArguments) {
        if (extraArguments.length == 0) {
            this.sendFailed("Expected at least 3 arguments!", worldName);
            return false;
        } else {
            int goal;
            try {
                goal = Integer.parseInt(extraArguments[0]);
            } catch (NumberFormatException var6) {
                this.sendFailed("Invalid win goal amount '" + extraArguments[0] + "'", worldName);
                return false;
            }

            settings.completeGoal(goal);
            this.sendSuccess("Set complete goal to " + goal, worldName);
            return true;
        }
    }

    public boolean setDifferentCardPerTeam(BingoSettingsBuilder settings, String worldName, String[] extraArguments) {
        if (extraArguments.length != 1) {
            this.sendFailed("Expected 3 arguments!", worldName);
            return false;
        } else {
            boolean value = extraArguments[0].equals("true");
            settings.differentCardPerTeam(value);
            this.sendSuccess((value ? "Enabled" : "Disabled") + " separate cards per team", worldName);
            return true;
        }
    }

    public boolean end(String worldName) {
        if (this.manager.endGame(worldName)) {
            this.sendSuccess("Game forcefully ended!", worldName);
            return true;
        } else {
            this.sendFailed("Could not end the game, see console for details.", worldName);
            return false;
        }
    }

    public boolean preset(BingoSettingsBuilder settingsBuilder, String sessionName, String[] extraArguments) {
        if (extraArguments.length != 2) {
            this.sendFailed("Expected 4 arguments!", sessionName);
            return false;
        } else {
            BingoSettingsData settingsData = new BingoSettingsData();
            String path = extraArguments[1];
            if (path.isBlank()) {
                this.sendFailed("Please enter a valid preset name", sessionName);
                return false;
            } else {
                String var6 = extraArguments[0];
                switch (var6) {
                    case "save":
                        settingsData.saveSettings(path, settingsBuilder.view());
                        this.sendSuccess("Saved settings to '" + path + "'.", sessionName);
                        break;
                    case "load":
                        BingoSettings settings = settingsData.getSettings(path);
                        if (settings == null) {
                            this.sendFailed("Invalid settings path " + path, sessionName);
                            return false;
                        }

                        settingsBuilder.fromOther(settings);
                        this.sendSuccess("Loaded settings from '" + path + "'.", sessionName);
                        break;
                    case "remove":
                        settingsData.removeSettings(path);
                        this.sendSuccess("Removed settings preset '" + path + "'.", sessionName);
                        break;
                    case "default":
                        settingsData.setDefaultSettings(path);
                        this.sendSuccess("Set '" + path + "' as default settings for new worlds.", sessionName);
                }

                return true;
            }
        }
    }

    private boolean addPlayerToSession(String... args) {
        String worldName = args[0];
        if (args.length != 2) {
            this.sendFailed("Expected 3 arguments!", worldName);
            return false;
        } else {
            String playerName = args[1];
            Player player = Bukkit.getPlayer(playerName);
            if (player == null) {
                this.sendFailed("Player " + playerName + " could not be found.", worldName);
                return false;
            } else if (!this.manager.teleportPlayerToSession(player, worldName)) {
                this.sendFailed("Could not teleport player to invalid world.", worldName);
                return false;
            } else {
                this.sendSuccess("Teleported " + playerName + " to " + worldName, worldName);
                return true;
            }
        }
    }

    private boolean removePlayerFromSession(String... args) {
        String worldName = args[0];
        if (args.length != 3) {
            this.sendFailed("Expected 4 arguments!", worldName);
            return false;
        } else {
            String playerName = args[1];
            Player player = Bukkit.getPlayer(playerName);
            if (player == null) {
                this.sendFailed("Player " + playerName + " could not be found.", worldName);
                return false;
            } else {
                BingoSession session = this.manager.getSession(worldName);
                if (session != null && session.ownsWorld(player.getWorld())) {
                    String targetWorldName = args[2];
                    World world = Bukkit.getWorld(targetWorldName);
                    if (world == null) {
                        this.sendFailed("Could not teleport player to invalid world " + targetWorldName + ".", worldName);
                        return false;
                    } else if (!player.teleport(world.getSpawnLocation(), TeleportCause.PLUGIN)) {
                        this.sendFailed("Could not teleport player to " + targetWorldName + ".", worldName);
                        return false;
                    } else {
                        this.sendSuccess("Teleported " + playerName + " to " + targetWorldName, worldName);
                        return true;
                    }
                } else {
                    this.sendFailed("Player cannot be teleported. " + playerName + " is not in " + worldName, worldName);
                    return false;
                }
            }
        }
    }

    private boolean removeAllPlayersFromSession(String... args) {
        String worldName = args[0];
        if (args.length != 2) {
            this.sendFailed("Expected 3 arguments!", worldName);
            return false;
        } else {
            BingoSession session = this.manager.getSession(worldName);
            if (session == null) {
                this.sendFailed("Could not remove players from this world, invalid session", worldName);
                return false;
            } else {
                String targetWorldName = args[1];
                World world = Bukkit.getWorld(targetWorldName);
                if (world == null) {
                    this.sendFailed("Could not teleport players to invalid world " + targetWorldName + ".", worldName);
                    return false;
                } else {
                    Set<Player> allPlayers = session.getPlayersInWorld();
                    int playerCount = allPlayers.size();
                    int playersLeft = playerCount;

                    for (Player player : session.getPlayersInWorld()) {
                        if (!session.ownsWorld(player.getWorld())) {
                            ConsoleMessenger.log("Player '" + player.getName() + "' cannot be kicked from the session " + targetWorldName);
                        } else if (!player.teleport(world.getSpawnLocation(), TeleportCause.PLUGIN)) {
                            ConsoleMessenger.bug("Could not teleport player '" + player.getName() + "'(" + player.getUniqueId() + ") for some reason", this);
                        } else {
                            playersLeft--;
                        }
                    }

                    this.sendSuccess(
                        "Teleported " + (playerCount - playersLeft) + " out of " + playerCount + " players in " + worldName + " to " + targetWorldName,
                        worldName
                    );
                    return true;
                }
            }
        }
    }

    private Boolean voteForPlayer(String[] args) {
        String sessionName = args[0];
        if (args.length != 4) {
            this.sendFailed("Expected 5 arguments!", sessionName);
            return false;
        } else {
            BingoSession session = this.manager.getSession(sessionName);
            if (session == null) {
                this.sendFailed("Cannot cast a vote in this world (bingo is not being played here!).", sessionName);
                return false;
            } else {
                Player player = Bukkit.getPlayer(args[1]);
                if (player == null) {
                    this.sendFailed("Player '" + args[1] + "' does not exist!", sessionName);
                    return false;
                } else {
                    String category = args[2];
                    String voteFor = args[3];
                    if (session.phase() instanceof PregameLobby lobby) {
                        BingoConfigurationData.VoteList var11 = this.manager.getGameConfig().getOptionValue(BingoOptions.VOTE_LIST);
                        switch (category) {
                            case "kits":
                                if (!var11.kits().contains(voteFor)) {
                                    this.sendFailed("Cannot vote for kit " + voteFor + ", kit does not appear in vote list.", sessionName);
                                    return false;
                                }

                                if (!PlayerKit.fromConfig(voteFor).isValid()) {
                                    this.sendFailed("Cannot vote for kit " + voteFor + ", because it does not exist.", sessionName);
                                    return false;
                                }

                                lobby.voteKit(voteFor, player);
                                break;
                            case "gamemodes":
                                if (!var11.gamemodes().contains(voteFor)) {
                                    this.sendFailed("Cannot vote for gamemode " + voteFor + ", gamemode does not appear in vote list.", sessionName);
                                    return false;
                                }

                                lobby.voteGamemode(voteFor, player);
                                break;
                            case "cards":
                                if (!var11.cards().contains(voteFor)) {
                                    this.sendFailed("Cannot vote for card " + voteFor + ", card does not appear in vote list.", sessionName);
                                    return false;
                                }

                                lobby.voteCard(voteFor, player);
                                break;
                            case "cardsizes":
                                if (!var11.cardSizes().contains(voteFor)) {
                                    this.sendFailed("Cannot vote for card size " + voteFor + ", card size does not appear in vote list.", sessionName);
                                    return false;
                                }

                                lobby.voteCardsize(voteFor, player);
                                break;
                            default:
                                this.sendFailed("Cannot vote for '" + category + "', category does not exist in the vote list!", sessionName);
                                return false;
                        }

                        this.sendSuccess(player.displayName().append((Component)Component.text(" voted for " + category + " " + voteFor)), sessionName);
                        return true;
                    } else {
                        this.sendFailed("Cannot vote for player, game is not in lobby phase.", sessionName);
                        return false;
                    }
                }
            }
        }
    }

    private boolean playerDataCommand(String... args) {
        String sessionName = args[0];
        if (args.length != 3) {
            return false;
        } else {
            PlayerSerializationData playerData = this.manager.getPlayerData();
            String playerName = args[2];
            Player player = Bukkit.getPlayer(playerName);
            if (player == null) {
                this.sendFailed("Cannot edit player data, player " + playerName + " not found", sessionName);
                return false;
            } else {
                String var6 = args[1];

                return switch (var6) {
                    case "load" -> {
                        SerializablePlayer data = playerData.loadPlayer(player);
                        if (data == null) {
                            this.sendFailed("Cannot load player data, no data saved for " + playerName, sessionName);
                            yield false;
                        } else {
                            this.sendSuccess("Loaded player data for " + playerName, sessionName);
                            yield true;
                        }
                    }
                    case "save" -> {
                        SerializablePlayer data = SerializablePlayer.fromPlayer(BingoReloaded.getInstance(), player);
                        playerData.savePlayer(data, true);
                        this.sendSuccess("Saved player data for " + playerName, sessionName);
                        yield true;
                    }
                    case "remove" -> {
                        playerData.removePlayer(player.getUniqueId());
                        this.sendSuccess("Removed previously saved player data for " + playerName, sessionName);
                        yield true;
                    }
                    default -> false;
                };
            }
        }
    }

    private void sendSuccess(String message, String sessionName) {
        this.sendSuccess(Component.text(message), sessionName);
    }

    private void sendFailed(String message, String sessionName) {
        this.sendFailed(Component.text(message), sessionName);
    }

    private void sendSuccess(Component message, String sessionName) {
        this.currentSender.sendMessage(Component.text("(" + sessionName + ") ").append(message.color(NamedTextColor.GREEN)));
    }

    private void sendFailed(Component message, String sessionName) {
        this.currentSender.sendMessage(Component.text("(" + sessionName + ") ").append(message.color(NamedTextColor.RED)));
    }

    @Nullable
    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        return this.command.tabComplete(args);
    }
}
