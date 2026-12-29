package io.github.steaf23.bingoreloaded.data.serializers;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.data.config.BingoOptions;
import io.github.steaf23.bingoreloaded.cards.CardSize;
import io.github.steaf23.bingoreloaded.data.core.DataStorage;
import io.github.steaf23.bingoreloaded.data.core.tag.DataStorageSerializer;
import io.github.steaf23.bingoreloaded.data.core.tag.TagDataType;
import io.github.steaf23.bingoreloaded.gui.inventory.EffectOptionFlags;
import io.github.steaf23.bingoreloaded.settings.BingoGamemode;
import io.github.steaf23.bingoreloaded.settings.BingoSettings;
import io.github.steaf23.bingoreloaded.settings.PlayerKit;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class BingoSettingsStorageSerializer implements DataStorageSerializer<BingoSettings> {
    public void toDataStorage(@NotNull DataStorage storage, @NotNull BingoSettings value) {
        storage.setString("card", value.card());
        storage.setString("mode", value.mode().getDataName());
        storage.setInt("size", value.size().size);
        storage.setInt("seed", value.seed());
        storage.setString("kit", value.kit().configName);
        storage.setList("effects", TagDataType.STRING, enumSetToList(value.effects()));
        storage.setInt("team_size", value.maxTeamSize());
        storage.setInt("duration", value.countdownDuration());
        storage.setNamespacedKey("countdown_type", value.countdownType().key());
        storage.setInt("hotswap_goal", value.hotswapGoal());
        storage.setBoolean("expire_hotswap_tasks", value.expireHotswapTasks());
        storage.setInt("complete_goal", value.completeGoal());
        storage.setBoolean("different_card_per_team", value.differentCardPerTeam());
        storage.setInt("win_score", value.winScore());
        storage.setInt("line_goal", value.lineGoal());
    }

    @Nullable
    public BingoSettings fromDataStorage(@NotNull DataStorage storage) {
        CardSize size = CardSize.fromWidth(storage.getInt("size", 5));
        return new BingoSettings(
            storage.getString("card", ""),
            BingoGamemode.fromDataString(storage.getString("mode", "")),
            size,
            storage.getInt("seed", 0),
            PlayerKit.fromConfig(storage.getString("kit", "")),
            enumSetFromList(EffectOptionFlags.class, storage.getList("effects", TagDataType.STRING)),
            storage.getInt("team_size", 1),
            BingoSettings.CountdownType.fromNamespace(storage.getNamespacedKey("countdown_type")),
            storage.getInt("duration", 0),
            storage.getInt("hotswap_goal", 10),
            storage.getBoolean("expire_hotswap_tasks", true),
            storage.getInt("complete_goal", size.fullCardSize),
            storage.getBoolean("different_card_per_team", false),
            // 旧预设没存过目标分，用配置文件里的
            storage.getInt("win_score", BingoReloaded.getInstance().config().getOptionValue(BingoOptions.SLATT_WIN_SCORE)),
            storage.getInt("line_goal", 1)
        );
    }

    private static List<String> enumSetToList(EnumSet<? extends Enum<?>> set) {
        List<String> list = new ArrayList<>();
        set.forEach(entry -> list.add(entry.name()));
        return list;
    }

    private static <E extends Enum<E>> EnumSet<E> enumSetFromList(Class<E> enumType, List<String> list) {
        EnumSet<E> result = EnumSet.noneOf(enumType);
        list.forEach(entry -> result.add(Enum.valueOf(enumType, entry)));
        return result;
    }
}
