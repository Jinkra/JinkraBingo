package io.github.steaf23.bingoreloaded.gameloop.vote;

import io.github.steaf23.bingoreloaded.data.BingoCardData;
import io.github.steaf23.bingoreloaded.data.BingoMessage;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.jetbrains.annotations.NotNull;

public class CardCategory extends VoteCategory<String> {
    public CardCategory() {
        super("card", BingoMessage.OPTIONS_CARD.asPhrase());
    }

    @NotNull
    @Override
    List<String> getValidValues() {
        return new BingoCardData().getCardNames().stream().toList();
    }

    String createResultForValue(String value) {
        return value;
    }

    @Override
    public Component getValueComponent(String value) {
        return ((TextComponent)Component.text(value).color(NamedTextColor.LIGHT_PURPLE)).decorate(TextDecoration.ITALIC);
    }
}
