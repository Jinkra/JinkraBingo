package io.github.steaf23.bingoreloaded.slatt;

import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.io.File;
import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/** 一份存在硬盘上的成员名单，例如直播成员、裁判成员。 */
final class SlattMembers {
    private final String key;
    private final String label;
    private final Set<UUID> members = new LinkedHashSet<>();
    private File file;

    SlattMembers(String key, String label) {
        this.key = key;
        this.label = label;
    }

    void load(JavaPlugin plugin) {
        this.file = new File(plugin.getDataFolder(), this.key + ".yml");
        this.members.clear();
        if (this.file.exists()) {
            for (String raw : YamlConfiguration.loadConfiguration(this.file).getStringList(this.key)) {
                try {
                    this.members.add(UUID.fromString(raw));
                } catch (IllegalArgumentException e) {
                    ConsoleMessenger.warn("SLATT: " + this.file.getName() + " 里有无法解析的 UUID: " + raw);
                }
            }

            ConsoleMessenger.log("SLATT: 已载入 " + this.members.size() + " 名" + this.label);
        }
    }

    boolean contains(UUID id) {
        return this.members.contains(id);
    }

    boolean add(UUID id) {
        return this.members.add(id) && this.save();
    }

    boolean remove(UUID id) {
        return this.members.remove(id) && this.save();
    }

    List<UUID> all() {
        return List.copyOf(this.members);
    }

    private boolean save() {
        if (this.file != null) {
            YamlConfiguration config = new YamlConfiguration();
            config.set(this.key, this.members.stream().map(UUID::toString).toList());

            try {
                config.save(this.file);
            } catch (IOException e) {
                ConsoleMessenger.error("SLATT: 保存 " + this.file.getName() + " 失败: " + e.getMessage());
            }
        }

        return true;
    }
}
