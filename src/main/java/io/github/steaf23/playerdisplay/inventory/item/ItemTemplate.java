package io.github.steaf23.playerdisplay.inventory.item;

import com.google.common.collect.ImmutableMultimap;
import io.github.steaf23.playerdisplay.PlayerDisplay;
import io.github.steaf23.playerdisplay.inventory.item.action.MenuAction;
import io.github.steaf23.playerdisplay.util.PDCHelper;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.format.TextDecoration.State;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class ItemTemplate {
    public static final ItemTemplate EMPTY = new ItemTemplate(Material.AIR);
    public static final Set<Material> LEATHER_ARMOR = Set.of(
        Material.LEATHER_CHESTPLATE, Material.LEATHER_BOOTS, Material.LEATHER_LEGGINGS, Material.LEATHER_HELMET
    );
    private int slot = 0;
    private Material material;
    private Component name;
    private final Map<String, ItemTemplate.DescriptionSection> description = new HashMap<>();
    private int amount = 1;
    private boolean glowing = false;
    private String compareKey = null;
    private final Map<Enchantment, Integer> enchantments = new HashMap<>();
    private final List<Function<ItemMeta, ItemMeta>> metaModifiers = new ArrayList<>();
    private Integer maxDamage = null;
    private int currentDamage = 0;
    private int customModelData = 0;
    private ItemTemplate texturedVariant = null;
    private MenuAction action;

    public ItemTemplate(Material material) {
        this.material = material;
    }

    public ItemTemplate(Material material, @Nullable Component name, Component... lore) {
        this.material = material;
        this.name = name;
        this.setLore(lore);
    }

    public ItemTemplate(int slot, Material material) {
        this.slot = slot;
        this.material = material;
    }

    public ItemTemplate(int slotX, int slotY, Material material) {
        this(slotFromXY(slotX, slotY), material);
    }

    public ItemTemplate(int slotX, int slotY, Material material, Component name, Component... lore) {
        this(slotFromXY(slotX, slotY), material, name, lore);
    }

    public ItemTemplate(int slot, Material material, Component name, Component... lore) {
        this.slot = slot;
        this.material = material;
        this.name = name;
        this.setLore(lore);
    }

    @NotNull
    public String getPlainTextName() {
        return this.name == null ? "" : PlainTextComponentSerializer.plainText().serialize(this.name);
    }

    public Component getName() {
        return this.name;
    }

    public ItemTemplate setName(@Nullable Component name) {
        this.name = name;
        return this;
    }

    public ItemTemplate setLore(Component... lore) {
        return lore.length == 0 ? this : this.addDescription("lore", 0, lore);
    }

    public ItemTemplate addDescription(String name, int priority, Component... description) {
        if (description.length < 1) {
            return this;
        } else {
            this.description.put(name, new ItemTemplate.DescriptionSection(priority, description));
            return this;
        }
    }

    public int getSlot() {
        return this.slot;
    }

    public ItemTemplate setSlot(int slotX, int slotY) {
        return this.setSlot(slotFromXY(slotX, slotY));
    }

    public ItemTemplate setSlot(int slot) {
        this.slot = slot;
        return this;
    }

    public ItemTemplate setMaterial(Material material) {
        this.material = material;
        return this;
    }

    public int getAmount() {
        return this.amount;
    }

    public ItemTemplate setAmount(int amount) {
        this.amount = Math.clamp((long)amount, 1, 64);
        return this;
    }

    public boolean isGlowing() {
        return this.glowing;
    }

    public ItemTemplate setGlowing(boolean enable) {
        this.glowing = enable;
        return this;
    }

    public ItemTemplate setCompareKey(String key) {
        this.compareKey = key;
        return this;
    }

    public String getCompareKey() {
        return this.compareKey == null ? "" : this.compareKey;
    }

    public boolean isCompareKeyEqual(ItemStack other) {
        return isCompareKeyEqual(other, this.compareKey);
    }

    public static boolean isCompareKeyEqual(ItemStack stack, String compareKey) {
        if (compareKey == null) {
            return false;
        } else {
            return stack != null && stack.hasItemMeta()
                ? PDCHelper.getStringFromPdc(stack.getItemMeta().getPersistentDataContainer(), "compare_key").equals(compareKey)
                : false;
        }
    }

    public ItemTemplate setLeatherColor(@NotNull TextColor color) {
        return this.addMetaModifier(meta -> {
            if (meta instanceof LeatherArmorMeta armorMeta) {
                armorMeta.setColor(Color.fromRGB(color.red(), color.green(), color.blue()));
                return armorMeta;
            } else {
                return meta;
            }
        });
    }

    public ItemTemplate setAction(@Nullable MenuAction action) {
        this.action = action;
        if (action == null) {
            return this;
        } else {
            action.setItem(this);
            return this;
        }
    }

    public MenuAction getAction() {
        return this.action;
    }

    public ItemTemplate addEnchantment(Enchantment enchantment, int level) {
        this.enchantments.put(enchantment, level);
        return this;
    }

    public ItemTemplate setDamage(int byAmount) {
        this.currentDamage = Math.max(this.currentDamage - byAmount, 0);
        return this;
    }

    public ItemTemplate setMaxDamage(@Nullable Integer damage) {
        this.maxDamage = damage;
        this.currentDamage = this.maxDamage == null ? 0 : this.maxDamage;
        return this;
    }

    public ItemTemplate setCustomModelData(int data) {
        this.customModelData = data;
        return this;
    }

    public ItemTemplate setTexturedVariant(ItemTemplate item) {
        this.texturedVariant = item;
        return this;
    }

    public void useItem(MenuAction.ActionArguments arguments) {
        if (this.action != null) {
            this.action.use(arguments);
        }
    }

    public boolean isEmpty() {
        return this.material.isAir();
    }

    public Material getMaterial() {
        return this.material;
    }

    public ItemTemplate copy() {
        ItemTemplate copy = new ItemTemplate(this.slot, this.material, this.name);
        copy.description.putAll(this.description);
        copy.amount = this.amount;
        copy.glowing = this.glowing;
        copy.compareKey = this.compareKey;
        copy.action = this.action;
        copy.enchantments.putAll(this.enchantments);
        copy.metaModifiers.addAll(this.metaModifiers);
        copy.maxDamage = this.maxDamage;
        copy.currentDamage = this.currentDamage;
        copy.customModelData = this.customModelData;
        copy.texturedVariant = this.texturedVariant == null ? null : this.texturedVariant.copy();
        return copy;
    }

    public ItemTemplate copyToSlot(int slotX, int slotY) {
        return this.copyToSlot(slotFromXY(slotX, slotY));
    }

    public ItemTemplate copyToSlot(int slot) {
        ItemTemplate copy = this.copy();
        copy.slot = slot;
        return copy;
    }

    public ItemTemplate addMetaModifier(Function<ItemMeta, ItemMeta> metaModifier) {
        this.metaModifiers.add(metaModifier);
        return this;
    }

    public ItemStack buildItem() {
        return this.buildItem(true);
    }

    public ItemStack buildItem(boolean hideAttributes) {
        return this.buildItem(hideAttributes, PlayerDisplay.useCustomTextures());
    }

    private ItemStack buildItem(boolean hideAttributes, boolean textured) {
        if (textured && this.texturedVariant != null) {
            return this.buildItem(hideAttributes, false);
        } else {
            List<Component> descriptionList = new ArrayList<>();
            this.description
                .values()
                .stream()
                .sorted(Comparator.comparingInt(a -> a.priority))
                .forEach(
                    section -> {
                        descriptionList.addAll(
                            Arrays.stream(section.text)
                                .map(c -> c.colorIfAbsent(NamedTextColor.WHITE).decorationIfAbsent(TextDecoration.ITALIC, State.FALSE))
                                .toList()
                        );
                        descriptionList.add(Component.text(" "));
                    }
                );
            if (!descriptionList.isEmpty()) {
                descriptionList.removeLast();
            }

            ItemStack stack = new ItemStack(this.material, this.amount);
            ItemMeta stackMeta = stack.getItemMeta();
            if (stackMeta == null) {
                return stack;
            } else {
                if (this.glowing) {
                    stackMeta.addEnchant(Enchantment.UNBREAKING, 1, true);
                }

                if (this.name != null) {
                    stackMeta.displayName(this.name.colorIfAbsent(NamedTextColor.WHITE).decorationIfAbsent(TextDecoration.ITALIC, State.FALSE));
                }

                if (!descriptionList.isEmpty()) {
                    stackMeta.lore(descriptionList);
                }

                if (this.maxDamage != null && stackMeta instanceof Damageable) {
                    ((Damageable)stackMeta).setMaxDamage(this.maxDamage);
                    ((Damageable)stackMeta).setDamage(this.currentDamage);
                }

                if (this.compareKey != null) {
                    PersistentDataContainer pdc = stackMeta.getPersistentDataContainer();
                    PDCHelper.addStringToPdc(pdc, "compare_key", this.compareKey);
                }

                stackMeta.addItemFlags(
                    ItemFlag.HIDE_ADDITIONAL_TOOLTIP,
                    ItemFlag.HIDE_ENCHANTS,
                    ItemFlag.HIDE_UNBREAKABLE,
                    ItemFlag.HIDE_DYE,
                    ItemFlag.HIDE_STORED_ENCHANTS,
                    ItemFlag.HIDE_ARMOR_TRIM
                );
                if (hideAttributes) {
                    stackMeta.setAttributeModifiers(ImmutableMultimap.of());
                    stackMeta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
                }

                stackMeta.setCustomModelData(this.customModelData);

                for (Function<ItemMeta, ItemMeta> modifier : this.metaModifiers) {
                    stackMeta = modifier.apply(stackMeta);
                }

                for (Enchantment enchantment : this.enchantments.keySet()) {
                    stackMeta.addEnchant(enchantment, this.enchantments.get(enchantment), true);
                }

                stack.setItemMeta(stackMeta);
                return stack;
            }
        }
    }

    public static int slotFromXY(int slotX, int slotY) {
        return 9 * slotY + slotX;
    }

    public static ItemTemplate createColoredLeather(TextColor color, Material leatherMaterial) {
        if (!LEATHER_ARMOR.contains(leatherMaterial)) {
            leatherMaterial = Material.LEATHER_CHESTPLATE;
        }

        ItemTemplate item = new ItemTemplate(leatherMaterial, Component.text(color.asHexString()).color(color));
        item.setLeatherColor(color);
        return item;
    }

    public static ItemStack colorItemStack(ItemStack input, TextColor color) {
        input = input.clone();
        input.editMeta(meta -> {
            if (meta instanceof LeatherArmorMeta armorMeta) {
                armorMeta.setColor(Color.fromRGB(color.red(), color.green(), color.blue()));
            }
        });
        return input;
    }

    static record DescriptionSection(int priority, Component[] text) {
    }
}
