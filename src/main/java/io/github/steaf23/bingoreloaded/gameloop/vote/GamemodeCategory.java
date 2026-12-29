package io.github.steaf23.bingoreloaded.gameloop.vote;

import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.settings.BingoGamemode;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class GamemodeCategory extends VoteCategory<BingoGamemode> {
    public GamemodeCategory() {
        super("gamemode", BingoMessage.OPTIONS_GAMEMODE.asPhrase());
    }

    @NotNull
    @Override
    List<String> getValidValues() {
        return List.of("regular", "lockout", "complete", "hotswap");
    }

    @Nullable
    BingoGamemode createResultForValue(String value) {
        return BingoGamemode.fromDataString(value, true);
    }

    @Override
    public Component getValueComponent(String value) {
        BingoGamemode mode = this.createResultForValue(value);
        return (Component)(mode == null ? Component.text("<null>") : mode.asComponent());
    }
}
