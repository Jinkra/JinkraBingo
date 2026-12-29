package io.github.steaf23.bingoreloaded.gui.inventory.card;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.data.TexturedMenuData;
import io.github.steaf23.bingoreloaded.gui.inventory.core.TexturedTitleBuilder;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;

public class SlotBackgroundRenderer {
    public static final int SLOT_TEXTURE_WIDTH = 18;

    public static Component slotCompletedBackground(Map<Integer, TextColor> slots) {
        TexturedTitleBuilder result = new TexturedTitleBuilder();
        int spaces = 0;

        for (int y = 0; y < 6; y++) {
            TexturedMenuData.Texture slotTexture = getTextureForRow(y);

            for (int x = 0; x < 9; x++) {
                int index = x + y * 9;
                if (!slots.containsKey(index)) {
                    spaces += 18;
                } else {
                    result.addSpace(spaces + slotTexture.menuOffset()).addTexture(slotTexture, slots.get(index));
                    spaces = -4;
                }
            }

            spaces = 0;
            result.resetSpace();
        }

        return result.build();
    }

    public static TexturedMenuData.Texture getTextureForRow(int row) {
        return BingoReloaded.getInstance().getTextureData().getTexture("slot_row_" + row);
    }
}
