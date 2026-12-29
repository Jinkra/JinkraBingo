package io.github.steaf23.playerdisplay.inventory.item.action;

import io.github.steaf23.playerdisplay.PlayerDisplay;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.UserInputMenu;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import java.util.function.BiConsumer;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.HumanEntity;

public class NameEditAction extends MenuAction {
    private String value;
    private final BiConsumer<String, ItemTemplate> callback;
    private final MenuBoard board;
    private final Component prompt;

    public NameEditAction(Component prompt, MenuBoard board, BiConsumer<String, ItemTemplate> callback) {
        this(prompt, board, "", callback);
    }

    public NameEditAction(Component prompt, MenuBoard board, String startingValue, BiConsumer<String, ItemTemplate> callback) {
        this.callback = callback;
        this.board = board;
        this.prompt = prompt;
        this.value = startingValue;
    }

    @Override
    public void use(MenuAction.ActionArguments arguments) {
        this.renameItem(arguments.player());
    }

    protected void renameItem(HumanEntity player) {
        new UserInputMenu(this.board, this.prompt, result -> {
            this.value = result;
            this.item.setName(PlayerDisplay.MINI_BUILDER.deserialize(this.value));
            this.callback.accept(this.value, this.item);
        }, this.value).open(player);
    }
}
