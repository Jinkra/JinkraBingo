package io.github.steaf23.bingoreloaded.gui.inventory;

import io.github.steaf23.bingoreloaded.data.BingoMessage;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

public enum EffectOptionFlags {
    NIGHT_VISION(BingoMessage.EFFECTS_NIGHT_VISION),
    WATER_BREATHING(BingoMessage.EFFECTS_WATER_BREATH),
    FIRE_RESISTANCE(BingoMessage.EFFECTS_FIRE_RES),
    NO_FALL_DAMAGE(BingoMessage.EFFECTS_NO_FALL_DMG),
    SPEED(BingoMessage.EFFECTS_SPEED),
    NO_DURABILITY(BingoMessage.EFFECTS_NO_DURABILITY),
    KEEP_INVENTORY(BingoMessage.EFFECTS_KEEP_INVENTORY);

    private final BingoMessage nameMessage;

    private EffectOptionFlags(BingoMessage nameMessage) {
        this.nameMessage = nameMessage;
    }

    public Component displayName() {
        return this.nameMessage.asPhrase();
    }

    public static Component[] effectsToText(EnumSet<EffectOptionFlags> effects) {
        List<Component> result = new ArrayList<>();
        if (effects.isEmpty()) {
            result.add(Component.text("None", NamedTextColor.GRAY));
        } else {
            List<EffectOptionFlags> allEffects = effects.stream().toList();
            int effectCount = allEffects.size();
            boolean firstLine = true;

            for (int effectPair = 0; (double)effectPair < (double)effectCount / 2.0; effectPair++) {
                Component effectNameLeft = allEffects.get(effectPair * 2).displayName();
                Component prefix = Component.text(firstLine ? " - " : "   ");
                if (effectCount > effectPair * 2 + 1) {
                    Component effectNameRight = allEffects.get(effectPair * 2 + 1).displayName();
                    result.add(prefix.append(effectNameLeft.color(NamedTextColor.GRAY).append((Component)Component.text(", ")).append(effectNameRight)));
                } else {
                    result.add(prefix.append(effectNameLeft.color(NamedTextColor.GRAY)));
                }

                firstLine = false;
            }
        }

        return result.toArray(Component[]::new);
    }
}
