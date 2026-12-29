package io.github.steaf23.playerdisplay.inventory.item.action;

import io.github.steaf23.playerdisplay.PlayerDisplay;
import io.github.steaf23.playerdisplay.inventory.BasicMenu;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;

public class ComboBoxButtonAction extends MenuAction {
    private final Consumer<String> callback;
    private final List<String> options;
    private final List<ItemTemplate> optionItem;

    private ComboBoxButtonAction(Consumer<String> callback) {
        this.callback = callback;
        this.options = new ArrayList<>();
        this.optionItem = new ArrayList<>();
    }

    @Override
    public void use(MenuAction.ActionArguments arguments) {
        if (arguments.menu() instanceof BasicMenu basicMenu) {
            int newIndex = this.getSelectedOptionIndex();
            if (arguments.clickType().isLeftClick()) {
                newIndex = Math.floorMod(newIndex + 1, this.options.size());
            } else if (arguments.clickType().isRightClick()) {
                newIndex = Math.floorMod(newIndex - 1, this.options.size());
            }

            int finalNewIndex = newIndex;
            Bukkit.getScheduler().runTask(PlayerDisplay.getPlugin(), task -> {
                ItemTemplate newItem = this.optionItem.get(finalNewIndex);
                newItem.setAction(this);
                basicMenu.addItem(newItem);
                this.callback.accept(this.getSelectedOptionName());
            });
        }
    }

    public int getSelectedOptionIndex() {
        return this.options.indexOf(this.getSelectedOptionName());
    }

    public String getSelectedOptionName() {
        return this.item.getCompareKey();
    }

    public ComboBoxButtonAction addOption(String name, ItemTemplate data) {
        this.options.add(name);
        this.optionItem.add(data);
        data.setCompareKey(name);
        return this;
    }

    public static class Builder {
        private final List<ComboBoxButtonAction.Builder.ItemOption> options = new ArrayList<>();
        private Consumer<String> callback = s -> {
        };

        public Builder(@NotNull String key, @NotNull ItemTemplate item) {
            this.addOption(key, item);
        }

        public ComboBoxButtonAction.Builder setCallback(@NotNull Consumer<String> callback) {
            this.callback = callback;
            return this;
        }

        public ComboBoxButtonAction.Builder addOption(@NotNull String key, @NotNull ItemTemplate item) {
            this.options.add(new ComboBoxButtonAction.Builder.ItemOption(key, item));
            return this;
        }

        public ItemTemplate buildItem(int slot, String startingKey) {
            int startingIndex = 0;

            for (int i = 0; i < this.options.size(); i++) {
                if (this.options.get(i).key().equals(startingKey)) {
                    startingIndex = i;
                    break;
                }
            }

            return this.buildItem(slot, startingIndex);
        }

        public ItemTemplate buildItem(int slot) {
            return this.buildItem(slot, 0);
        }

        public ItemTemplate buildItem(int slot, int startingIndex) {
            if (startingIndex < 0 || startingIndex >= this.options.size()) {
                startingIndex = 0;
            }

            ItemTemplate result = this.options.get(startingIndex).item().setCompareKey(this.options.get(startingIndex).key()).copyToSlot(slot);
            ComboBoxButtonAction action = new ComboBoxButtonAction(this.callback);

            for (ComboBoxButtonAction.Builder.ItemOption option : this.options) {
                action.addOption(option.key(), option.item().copyToSlot(slot));
            }

            result.setAction(action);
            return result;
        }

        static record ItemOption(String key, ItemTemplate item) {
        }
    }
}
