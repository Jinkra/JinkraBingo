package io.github.steaf23.bingoreloaded.slatt;

import java.util.List;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/** 裁判成员：不是 OP 也能用裁判面板和对局管理指令。名单只有 OP 能改。 */
public final class SlattReferees {
    private static final SlattMembers MEMBERS = new SlattMembers("referees", "裁判成员");

    private SlattReferees() {
    }

    public static void load(JavaPlugin plugin) {
        MEMBERS.load(plugin);
    }

    /** 能不能打开裁判面板、管理对局。 */
    public static boolean canReferee(Player player) {
        return player.isOp() || isReferee(player.getUniqueId());
    }

    public static boolean isReferee(UUID playerId) {
        return MEMBERS.contains(playerId);
    }

    public static boolean add(UUID playerId) {
        return MEMBERS.add(playerId);
    }

    public static boolean remove(UUID playerId) {
        return MEMBERS.remove(playerId);
    }

    public static List<UUID> all() {
        return MEMBERS.all();
    }
}
