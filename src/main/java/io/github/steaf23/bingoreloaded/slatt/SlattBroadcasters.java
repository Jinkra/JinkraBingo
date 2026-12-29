package io.github.steaf23.bingoreloaded.slatt;

import java.util.List;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/** 直播成员：不参赛，只旁观，可以用直播控制台。 */
public final class SlattBroadcasters {
    private static final SlattMembers MEMBERS = new SlattMembers("broadcasters", "直播成员");

    private SlattBroadcasters() {
    }

    public static void load(JavaPlugin plugin) {
        MEMBERS.load(plugin);
    }

    /** 能不能打开直播控制台。裁判面板里也有它的入口，所以裁判可以。 */
    public static boolean canBroadcast(Player player) {
        return isBroadcaster(player.getUniqueId()) || SlattReferees.canReferee(player);
    }

    public static boolean isBroadcaster(UUID playerId) {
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

    public static int count() {
        return MEMBERS.all().size();
    }
}
