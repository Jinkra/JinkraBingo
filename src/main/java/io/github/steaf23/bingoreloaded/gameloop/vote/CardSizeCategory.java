package io.github.steaf23.bingoreloaded.gameloop.vote;

import io.github.steaf23.bingoreloaded.cards.CardSize;
import io.github.steaf23.bingoreloaded.data.BingoMessage;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.jetbrains.annotations.NotNull;

public class CardSizeCategory extends VoteCategory<CardSize> {
    public CardSizeCategory() {
        super("cardsize", BingoMessage.OPTIONS_CARDSIZE.asPhrase());
    }

    @NotNull
    @Override
    List<String> getValidValues() {
        return List.of("3", "5");
    }

    CardSize createResultForValue(String value) {
        try {
            int cardWidth = Integer.parseInt(value);
            return CardSize.fromWidth(cardWidth);
        } catch (NumberFormatException var3) {
            return null;
        }
    }

    @Override
    public Component getValueComponent(String value) {
        return CardSize.fromWidth(Integer.parseInt(value)).asComponent().color(NamedTextColor.YELLOW);
    }
}
