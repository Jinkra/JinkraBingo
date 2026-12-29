package io.github.steaf23.playerdisplay.util;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.jetbrains.annotations.NotNull;

public class TextColorGradient {
    Map<TextColor, Float> colors = new HashMap<>();

    public TextColorGradient addColor(@NotNull TextColor color, float position) throws IllegalArgumentException {
        if (!((double)position < 0.0) && !((double)position > 1.0)) {
            this.colors.put(color, position);
            return this;
        } else {
            throw new IllegalArgumentException("position must be between 0.0 and 1.0.");
        }
    }

    public boolean removeColor(@NotNull TextColor color) {
        return this.colors.remove(color) != null;
    }

    public TextColor sample(float position) {
        if (this.colors.isEmpty()) {
            return NamedTextColor.WHITE;
        } else if (this.colors.size() == 1) {
            return this.colors.keySet().stream().toList().getFirst();
        } else {
            List<TextColor> sortedColors = this.colors.entrySet().stream().sorted(Entry.comparingByValue()).map(Entry::getKey).toList();
            TextColor leftColor = sortedColors.get(0);
            TextColor rightColor = sortedColors.get(1);

            for (int i = 0; i < sortedColors.size() - 1; i++) {
                if (position >= this.colors.get(sortedColors.get(i)) && position <= this.colors.get(sortedColors.get(i + 1))) {
                    leftColor = sortedColors.get(i);
                    rightColor = sortedColors.get(i + 1);
                }
            }

            float leftPosition = this.colors.get(leftColor);
            float rightPosition = this.colors.get(rightColor);
            float lerpValue = ExtraMath.map(position, leftPosition, rightPosition, 0.0F, 1.0F);
            return lerpChatColor(leftColor, rightColor, lerpValue);
        }
    }

    public static TextColor lerpChatColor(@NotNull TextColor left, @NotNull TextColor right, float value) {
        int red = (int)ExtraMath.lerp((float)left.red(), (float)right.red(), value);
        int green = (int)ExtraMath.lerp((float)left.green(), (float)right.green(), value);
        int blue = (int)ExtraMath.lerp((float)left.blue(), (float)right.blue(), value);
        return TextColor.color(Math.clamp((long)red, 0, 255), Math.clamp((long)green, 0, 255), Math.clamp((long)blue, 0, 255));
    }
}
