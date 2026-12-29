package io.github.steaf23.bingoreloaded.command;

import io.github.steaf23.bingoreloaded.command.core.CommandTemplate;
import io.github.steaf23.bingoreloaded.command.core.SubCommand;
import io.github.steaf23.bingoreloaded.data.config.BingoConfigurationData;
import io.github.steaf23.bingoreloaded.data.config.BingoOptions;
import io.github.steaf23.bingoreloaded.data.config.ConfigurationOption;
import io.github.steaf23.bingoreloaded.util.BingoPlayerSender;
import io.github.steaf23.playerdisplay.PlayerDisplay;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.command.CommandSender;

public class BingoConfigCommand extends CommandTemplate {
    private final BingoConfigurationData configuration;

    public BingoConfigCommand(BingoConfigurationData configuration) {
        super(true, List.of("bingo.admin"));
        this.configuration = configuration;
    }

    private boolean readOption(CommandSender sender, String optionKey) {
        Optional<ConfigurationOption<?>> someOption = this.configuration.getOptionFromName(optionKey);
        if (someOption.isEmpty()) {
            BingoPlayerSender.sendMessage(PlayerDisplay.MINI_BUILDER.deserialize("Config option '<red>" + optionKey + "</red>' doesn't exist."), sender);
            return false;
        } else {
            ConfigurationOption<?> option = someOption.get();
            String value = this.configuration.getOptionValue(option).toString();
            BingoPlayerSender.sendMessage(
                PlayerDisplay.MINI_BUILDER
                    .deserialize("Config option <yellow>" + optionKey + "</yellow> is set to: ")
                    .append(Component.text(value).color(this.getColorOfOptionValue(value))),
                sender
            );
            return true;
        }
    }

    private boolean writeOption(CommandSender sender, String optionKey, String value) {
        Optional<ConfigurationOption<?>> someOption = this.configuration.getOptionFromName(optionKey);
        if (someOption.isEmpty()) {
            BingoPlayerSender.sendMessage(PlayerDisplay.MINI_BUILDER.deserialize("Config option '<red>" + optionKey + "</red>' doesn't exist."), sender);
            return false;
        } else {
            ConfigurationOption<?> option = someOption.get();
            if (!option.canBeEdited()) {
                BingoPlayerSender.sendMessage(
                    PlayerDisplay.MINI_BUILDER
                        .deserialize("<red>This option cannot be changed in-game. Please change it in the config.yml file and restart the server."),
                    sender
                );
                return false;
            } else if (!this.configuration.setOptionValueFromString(option, value)) {
                BingoPlayerSender.sendMessage(
                    PlayerDisplay.MINI_BUILDER.deserialize("The value of option <yellow>" + optionKey + "</yellow> cannot be set to value <red>" + value),
                    sender
                );
                return false;
            } else {
                String newValue = this.configuration.getOptionValue(option).toString();
                BingoPlayerSender.sendMessage(
                    PlayerDisplay.MINI_BUILDER
                        .deserialize("Value of option <yellow>" + optionKey + "</yellow> has been set to: ")
                        .append(Component.text(newValue).color(this.getColorOfOptionValue(newValue))),
                    sender
                );
                switch (option.getEditUpdateTime()) {
                    case IMMEDIATE:
                    default:
                        break;
                    case AFTER_GAME:
                        BingoPlayerSender.sendMessage(
                            PlayerDisplay.MINI_BUILDER.deserialize("<gold> This option will be applied to the world at the end of the current/ upcoming game"),
                            sender
                        );
                        break;
                    case AFTER_SESSION:
                        BingoPlayerSender.sendMessage(
                            PlayerDisplay.MINI_BUILDER
                                .deserialize("<gold> This option will be applied after the server has restarted or on a new world in configuration MULTIPLE"),
                            sender
                        );
                        break;
                    case AFTER_SERVER_RESTART:
                        BingoPlayerSender.sendMessage(
                            PlayerDisplay.MINI_BUILDER.deserialize("<gold> This option will be applied after the server has been restarted"), sender
                        );
                }

                PlayerDisplay.enableDebugLogging(this.configuration.getOptionValue(BingoOptions.ENABLE_DEBUG_LOGGING));
                return true;
            }
        }
    }

    private List<String> allOptionKeys() {
        return this.allOptionKeys(false);
    }

    private List<String> allOptionKeys(boolean onlyEditable) {
        return this.configuration.getAvailableOptions().stream().filter(o -> o.canBeEdited() || !onlyEditable).map(ConfigurationOption::getConfigName).toList();
    }

    @Override
    public SubCommand createCommand() {
        return new SubCommand("bingoconfig", args -> {
            if (this.getCurrentSender() == null) {
                return false;
            } else if (args.length == 1) {
                return this.readOption(this.getCurrentSender(), args[0]);
            } else {
                return args.length == 2 ? this.writeOption(this.getCurrentSender(), args[0], args[1]) : false;
            }
        }).addTabCompletion(args -> {
            return switch (args.length) {
                case 1 -> this.allOptionKeys(true);
                default -> List.of();
            };
        }).addUsage("<option> [new_value]");
    }

    private static boolean isValueNumeric(String value) {
        return value.matches("-?\\d+(\\.\\d+)?");
    }

    private TextColor getColorOfOptionValue(String value) {
        TextColor result = NamedTextColor.BLUE;
        if (isValueNumeric(value)) {
            result = NamedTextColor.AQUA;
        } else if (value.equals("false")) {
            result = NamedTextColor.RED;
        } else if (value.equals("true")) {
            result = NamedTextColor.GREEN;
        }

        return result;
    }
}
