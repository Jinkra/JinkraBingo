package io.github.steaf23.bingoreloaded.gameloop.vote;

import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.settings.PlayerKit;
import java.util.Arrays;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

public class KitCategory extends VoteCategory<PlayerKit> {
    public KitCategory() {
        super("kit", BingoMessage.OPTIONS_KIT.asPhrase());
    }

    @NotNull
    @Override
    List<String> getValidValues() {
        return Arrays.stream(PlayerKit.values()).filter(PlayerKit::isValid).map(kit -> kit.configName).toList();
    }

    PlayerKit createResultForValue(String value) {
        return PlayerKit.fromConfig(value);
    }

    @Override
    public Component getValueComponent(String value) {
        return this.createResultForValue(value).getDisplayName();
    }
}
