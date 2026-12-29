package io.github.steaf23.bingoreloaded.command.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

public class SubCommand {
    protected final List<SubCommand> subCommands = new ArrayList<>();
    protected final String name;
    private final Function<String[], Boolean> action;
    protected String usage;
    protected Function<String[], List<String>> tabCompletionForArgs;

    public SubCommand(String name, Function<String[], Boolean> action) {
        this.name = name;
        this.action = action;
        this.usage = "";
        this.tabCompletionForArgs = args -> List.of();
    }

    public SubCommand(String name) {
        this(name, null);
    }

    public SubCommand addSubCommand(SubCommand subCommand) {
        this.subCommands.add(subCommand);
        return this;
    }

    public SubCommand addUsage(String usage) {
        this.usage = usage;
        return this;
    }

    public SubCommand addTabCompletion(Function<String[], List<String>> tabCompletionForArgs) {
        this.tabCompletionForArgs = tabCompletionForArgs;
        return this;
    }

    public boolean execute(String... arguments) {
        if (this.subCommands.isEmpty()) {
            return this.action.apply(arguments);
        } else if (arguments.length == 0) {
            return false;
        } else {
            SubCommand cmd = this.getSubCommand(arguments[0]);
            return cmd != null ? cmd.execute(Arrays.copyOfRange(arguments, 1, arguments.length)) : false;
        }
    }

    public List<String> tabComplete(String... arguments) {
        if (this.subCommands.isEmpty()) {
            return this.tabCompletionForArgs.apply(arguments);
        } else if (arguments.length == 1) {
            return this.subCommands.stream().map(cmdx -> cmdx.name).collect(Collectors.toList());
        } else {
            SubCommand cmd = this.getSubCommand(arguments[0]);
            return cmd != null ? cmd.tabComplete(Arrays.copyOfRange(arguments, 1, arguments.length)) : List.of();
        }
    }

    public SubCommand getSubCommand(String name) {
        for (SubCommand subCommand : this.subCommands) {
            if (subCommand.name.equals(name)) {
                return subCommand;
            }
        }

        return null;
    }

    public String usage(String... arguments) {
        return "/" + this.determineUsage(arguments);
    }

    protected String determineUsage(String... arguments) {
        if (this.subCommands.isEmpty()) {
            return this.name + " " + this.usage;
        } else {
            SubCommand cmd = this.getSubCommand(arguments[0]);
            if (cmd != null) {
                return this.name + " " + cmd.determineUsage(Arrays.copyOfRange(arguments, 1, arguments.length));
            } else {
                return arguments.length == 1
                    ? this.name + " <" + this.subCommands.stream().map(subCommand -> subCommand.name).collect(Collectors.joining(" | ")) + ">"
                    : "";
            }
        }
    }
}
