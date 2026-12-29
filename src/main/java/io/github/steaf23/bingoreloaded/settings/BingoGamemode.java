package io.github.steaf23.bingoreloaded.settings;

import io.github.steaf23.bingoreloaded.data.BingoMessage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.text.format.TextColor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public enum BingoGamemode implements ComponentLike {
    REGULAR("regular", BingoMessage.MODE_REGULAR, TextColor.fromHexString("#309f14")),
    LINE("line", null, TextColor.fromHexString("#e0a010")),
    LOCKOUT("lockout", BingoMessage.MODE_LOCKOUT, TextColor.fromHexString("#8138d9")),
    COMPLETE("complete", BingoMessage.MODE_COMPLETE, TextColor.fromHexString("#3d6fe3")),
    HOTSWAP("hotswap", BingoMessage.MODE_HOTSWAP, TextColor.fromHexString("#dd5e20"));

    private final String configName;
    @Nullable
    private final BingoMessage displayMessage;
    private final TextColor color;

    private BingoGamemode(String configName, @Nullable BingoMessage displayMessage, TextColor color) {
        this.configName = configName;
        this.displayMessage = displayMessage;
        this.color = color;
    }

    public static BingoGamemode fromDataString(String data) {
        return fromDataString(data, false);
    }

    @Nullable
    public static BingoGamemode fromDataString(String data, boolean strict) {
        for (BingoGamemode mode : values()) {
            if (mode.configName.equals(data)) {
                return mode;
            }
        }

        return strict ? null : REGULAR;
    }

    public String getDataName() {
        return this.configName;
    }

    @NotNull
    @Override
    public Component asComponent() {
        // 连线模式是后加的，硬盘上的旧语言文件里没有它的名字
        Component name = this.displayMessage == null ? Component.text("连线模式") : this.displayMessage.asPhrase();
        return name.color(this.color);
    }

    public TextColor getColor() {
        return this.color;
    }
}
