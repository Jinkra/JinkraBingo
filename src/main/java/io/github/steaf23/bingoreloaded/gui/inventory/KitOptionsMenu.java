package io.github.steaf23.bingoreloaded.gui.inventory;

import io.github.steaf23.bingoreloaded.data.BingoMessage;
import io.github.steaf23.bingoreloaded.data.CustomKitData;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.settings.CustomKit;
import io.github.steaf23.bingoreloaded.settings.PlayerKit;
import io.github.steaf23.bingoreloaded.slatt.SlattMenu;
import io.github.steaf23.bingoreloaded.slatt.SlattUi;
import io.github.steaf23.playerdisplay.inventory.MenuBoard;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;

public class KitOptionsMenu extends SlattMenu {
    private final BingoSession session;

    public KitOptionsMenu(MenuBoard menuBoard, BingoSession session) {
        super(menuBoard, "初始套件", 5);
        this.session = session;
    }

    @Override
    protected void draw() {
        this.addKit(10, Material.WOODEN_PICKAXE, PlayerKit.HARDCORE, PlayerKit.HARDCORE.getDisplayName(), BingoMessage.KIT_HARDCORE_DESC.asMultiline());
        this.addKit(12, Material.IRON_PICKAXE, PlayerKit.NORMAL, PlayerKit.NORMAL.getDisplayName(), BingoMessage.KIT_NORMAL_DESC.asMultiline());
        this.addKit(14, Material.NETHERITE_PICKAXE, PlayerKit.OVERPOWERED, PlayerKit.OVERPOWERED.getDisplayName(), BingoMessage.KIT_OVERPOWERED_DESC.asMultiline());
        this.addKit(16, Material.ELYTRA, PlayerKit.RELOADED, PlayerKit.RELOADED.getDisplayName(), BingoMessage.KIT_RELOADED_DESC.asMultiline());
        CustomKitData data = new CustomKitData();
        int number = 1;

        for (PlayerKit kit : PlayerKit.customKits()) {
            CustomKit custom = data.getCustomKit(kit);
            int slot = 27 + number * 2 - 2;
            if (custom != null) {
                this.addKit(slot, Material.CHEST, kit, custom.name(), SlattUi.text("自定义套件 " + number, SlattUi.MUTED));
            } else {
                this.addItem(
                    new ItemTemplate(
                        slot,
                        Material.LIGHT_GRAY_DYE,
                        SlattUi.text("自定义套件 " + number + "（空）", SlattUi.MUTED),
                        SlattUi.text("把背包摆好，输入 /bingo kit add " + number + " 名称", SlattUi.MUTED)
                    )
                );
            }

            number++;
        }

        this.backButton(40);
    }

    private void addKit(int slot, Material icon, PlayerKit kit, Component name, Component... description) {
        boolean selected = this.session.settingsBuilder.view().kit() == kit;
        ItemTemplate item = new ItemTemplate(slot, icon, name, description)
            .addDescription("status", 5, selected ? SlattUi.text("✔ 正在使用", SlattUi.GOOD) : SlattUi.hint("点击使用"))
            .setGlowing(selected);
        this.addAction(item, args -> {
            this.session.settingsBuilder.kit(kit);
            this.close(args.player());
        });
    }
}
