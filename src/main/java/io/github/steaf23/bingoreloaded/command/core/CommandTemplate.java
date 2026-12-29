package io.github.steaf23.bingoreloaded.command.core;

import io.github.steaf23.playerdisplay.PlayerDisplay;
import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public abstract class CommandTemplate implements TabExecutor {
    private final boolean allowConsole;
    private final List<String> permissions;
    private final SubCommand command;
    private CommandSender currentSender = null;

    public CommandTemplate(boolean allowConsole, List<String> permissionWhitelist) {
        this.command = this.createCommand();
        this.allowConsole = allowConsole;
        this.permissions = permissionWhitelist;
    }

    public abstract SubCommand createCommand();

    @Override
    public boolean onCommand(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String[] strings) {
        if (commandSender instanceof ConsoleCommandSender && !this.allowConsole) {
            return false;
        } else {
            if (commandSender instanceof Player player) {
                boolean playerHasPermission = false;

                for (String permission : this.permissions) {
                    if (player.hasPermission(permission)) {
                        playerHasPermission = true;
                        break;
                    }
                }

                if (!playerHasPermission) {
                    return false;
                }
            }

            this.currentSender = commandSender;
            if (!this.command.execute(strings)) {
                commandSender.sendMessage(PlayerDisplay.MINI_BUILDER.deserialize("<dark_gray> - <red>Usage: " + this.command.usage(strings)));
            }

            return true;
        }
    }

    @Nullable
    @Override
    public List<String> onTabComplete(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String[] strings) {
        return this.command.tabComplete(strings);
    }

    public CommandSender getCurrentSender() {
        return this.currentSender;
    }
}
