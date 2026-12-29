package io.github.steaf23.playerdisplay.inventory.item.action;

import io.github.steaf23.playerdisplay.inventory.Menu;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

public class ToggleButtonAction extends MenuAction {
    private boolean enabled;
    private final Consumer<Boolean> callback;

    public ToggleButtonAction(Consumer<Boolean> callback) {
        this(false, callback);
    }

    public ToggleButtonAction(boolean startEnabled, Consumer<Boolean> callback) {
        this.enabled = startEnabled;
        this.callback = callback;
    }

    @Override
    public void setItem(@NotNull ItemTemplate item) {
        super.setItem(item);
        item.setGlowing(this.enabled);
        item.addDescription("input", 10, Menu.INPUT_LEFT_CLICK.append((Component)Component.text("toggle")));
    }

    @Override
    public void use(MenuAction.ActionArguments arguments) {
        this.enabled = !this.enabled;
        if (this.item != null) {
            this.item.setGlowing(this.enabled);
        }

        this.callback.accept(this.enabled);
    }

    public boolean getValue() {
        return this.enabled;
    }
}
