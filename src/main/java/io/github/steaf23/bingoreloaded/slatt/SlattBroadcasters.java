package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.io.File;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class SlattBroadcasters {
    private static final String FILE_NAME = "broadcasters.yml";
    private static final String KEY = "broadcasters";
    private static final Set<UUID> members = new HashSet<>();
    private static File file;

    private SlattBroadcasters() {
    }

    public static void load(JavaPlugin plugin) {
        file = new File(plugin.getDataFolder(), "broadcasters.yml");
        members.clear();
        if (file.exists()) {
            YamlConfiguration config = YamlConfiguration.loadConfiguration(file);

            for (String raw : config.getStringList("broadcasters")) {
                try {
                    members.add(UUID.fromString(raw));
                } catch (IllegalArgumentException var5) {
                    ConsoleMessenger.warn("SLATT: broadcasters.yml 里有无法解析的 UUID: " + raw);
                }
            }

            ConsoleMessenger.log("SLATT: 已载入 " + members.size() + " 名直播成员");
        }
    }

    private static void save() {
        if (file != null) {
            YamlConfiguration config = new YamlConfiguration();
            config.set("broadcasters", members.stream().map(UUID::toString).toList());

            try {
                config.save(file);
            } catch (IOException var2) {
                ConsoleMessenger.error("SLATT: 保存 broadcasters.yml 失败: " + var2.getMessage());
            }
        }
    }

    public static boolean isBroadcaster(UUID playerId) {
        return members.contains(playerId);
    }

    public static boolean add(UUID playerId) {
        if (!members.add(playerId)) {
            return false;
        } else {
            save();
            return true;
        }
    }

    public static boolean remove(UUID playerId) {
        if (!members.remove(playerId)) {
            return false;
        } else {
            save();
            return true;
        }
    }

    public static List<UUID> all() {
        return List.copyOf(members);
    }

    public static int count() {
        return members.size();
    }
}
