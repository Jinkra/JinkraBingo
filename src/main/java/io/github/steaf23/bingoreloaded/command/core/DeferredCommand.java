package io.github.steaf23.bingoreloaded.command.core;

import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class DeferredCommand extends SubCommand {
    private final String deferredArgument;

    public DeferredCommand(String name, String deferredArgumentName) {
        super(name);
        this.deferredArgument = deferredArgumentName;
    }

    @Override
    public List<String> tabComplete(String... arguments) {
        String deferred = "<" + this.deferredArgument + ">";
        if (arguments.length <= 1) {
            if (this.tabCompletionForArgs != null) {
                List<String> completions = this.tabCompletionForArgs.apply(arguments);
                return !completions.isEmpty() ? this.tabCompletionForArgs.apply(arguments) : List.of(deferred);
            } else {
                return List.of(deferred);
            }
        } else if (arguments.length == 2) {
            return this.subCommands.stream().map(cmdx -> cmdx.name).collect(Collectors.toList());
        } else {
            SubCommand cmd = this.getSubCommand(arguments[1]);
            String userArgument = arguments[0];
            if (cmd != null) {
                String[] finalArguments = Arrays.copyOfRange(arguments, 1, arguments.length);
                finalArguments[0] = userArgument;
                return cmd.tabComplete(finalArguments);
            } else {
                return List.of();
            }
        }
    }

    @Override
    public boolean execute(String... arguments) {
        if (this.subCommands.isEmpty()) {
            ConsoleMessenger.bug("Wrongly formatted command by plugin {this is a developer mistake!}", this);
            return false;
        } else if (arguments.length <= 1) {
            return false;
        } else {
            SubCommand cmd = this.getSubCommand(arguments[1]);
            String userArgument = arguments[0];
            if (cmd != null) {
                String[] finalArguments = Arrays.copyOfRange(arguments, 1, arguments.length);
                finalArguments[0] = userArgument;
                return cmd.execute(finalArguments);
            } else {
                return false;
            }
        }
    }

    @Override
    protected String determineUsage(String... arguments) {
        if (this.subCommands.isEmpty()) {
            return this.name + " " + this.usage;
        } else if (arguments.length <= 2) {
            return this.name
                + " <"
                + this.deferredArgument
                + "> <"
                + this.subCommands.stream().map(subCommand -> subCommand.name).collect(Collectors.joining(" | "))
                + ">";
        } else {
            SubCommand cmd = this.getSubCommand(arguments[1]);
            String userArgument = arguments[0];
            if (cmd != null) {
                String[] finalArguments = Arrays.copyOfRange(arguments, 1, arguments.length);
                finalArguments[0] = userArgument;
                return this.name + " <" + this.deferredArgument + "> " + cmd.determineUsage(finalArguments);
            } else {
                return this.name;
            }
        }
    }
}
