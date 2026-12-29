package io.github.steaf23.bingoreloaded.data;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.data.core.DataAccessor;
import io.github.steaf23.bingoreloaded.hologram.HologramBuilder;
import java.util.Arrays;
import java.util.UUID;
import javax.annotation.Nullable;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class BingoStatData {
    private final DataAccessor data = BingoReloaded.getDataAccessor("data/player_stats");

    public int getPlayerStat(UUID playerId, BingoStatType statType) {
        if (statType == BingoStatType.PLAYED) {
            return this.getPlayerStat(playerId, BingoStatType.WINS) + this.getPlayerStat(playerId, BingoStatType.LOSSES);
        } else if (statType.idx < 0) {
            return 0;
        } else {
            String statsString = this.getPlayerData(playerId);
            String[] stats = statsString.split(";");
            return Integer.parseInt(stats[statType.idx]);
        }
    }

    public void incrementPlayerStat(Player player, BingoStatType statType) {
        this.incrementPlayerStat(player.getUniqueId(), statType, 1);
    }

    public void incrementPlayerStat(UUID playerId, BingoStatType statType, int by) {
        this.setPlayerStat(playerId, statType, this.getPlayerStat(playerId, statType) + by);
    }

    public void setPlayerStat(UUID playerId, BingoStatType statType, int value) {
        if (statType.idx >= 0) {
            String statsString = this.getPlayerData(playerId);
            String[] stats = statsString.split(";");
            String newStat = Integer.toString(value);
            stats[statType.idx] = newStat;
            this.setPlayerData(playerId, String.join(";", stats));
        }
    }

    public HologramBuilder asHologram(int firstEntry, int entriesPerPage, @Nullable BingoStatType sortedBy) {
        return new HologramBuilder(null);
    }

    public Component getPlayerStatsFormatted(UUID playerId) {
        String stats = this.getPlayerData(playerId);
        String[] statList = stats.split(";");
        String playerName = Bukkit.getOfflinePlayer(playerId).getName();
        if (playerName == null) {
            return Component.text("Statistics for invalid id " + playerId + " unavailable.");
        } else {
            Component[] text = BingoMessage.configStringAsMultiline(
                "{0}'s statistics: Wins: {1}, Losses: {2}, Games finished: {3}, Tasks completed: {4}, Tasks Completed Record: {5}, Wand uses: {6}",
                NamedTextColor.GREEN,
                Component.text(playerName, NamedTextColor.YELLOW, TextDecoration.BOLD),
                Component.text(statList[0], NamedTextColor.WHITE, TextDecoration.BOLD),
                Component.text(statList[1], NamedTextColor.WHITE, TextDecoration.BOLD),
                Component.text(Integer.parseInt(statList[0]) + Integer.parseInt(statList[1]), NamedTextColor.WHITE, TextDecoration.BOLD),
                Component.text(statList[2], NamedTextColor.WHITE, TextDecoration.BOLD),
                Component.text(statList[3], NamedTextColor.WHITE, TextDecoration.BOLD),
                Component.text(statList[4], NamedTextColor.WHITE, TextDecoration.BOLD)
            );
            return Arrays.stream(text).reduce(Component::append).get();
        }
    }

    public Component getPlayerStatsFormatted(String playerName) {
        UUID playerId = this.getPlayerUUID(playerName);
        return this.getPlayerStatsFormatted(playerId);
    }

    private String getPlayerData(UUID playerId) {
        return this.data.getString(playerId.toString(), "0;0;0;0;0");
    }

    @NotNull
    private UUID getPlayerUUID(String playerName) {
        OfflinePlayer player = Bukkit.getOfflinePlayer(playerName);
        return player.getUniqueId();
    }

    private void setPlayerData(UUID playerId, String statData) {
        this.data.setString(playerId.toString(), statData);
        this.data.saveChanges();
    }
}
