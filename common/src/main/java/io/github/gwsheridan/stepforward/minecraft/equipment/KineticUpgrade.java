package io.github.gwsheridan.stepforward.minecraft.equipment;

import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;

public enum KineticUpgrade {
    STEP_HEIGHT("step_height", 1, 4),
    IMPACT_ABSORPTION("impact_absorption", 2, 3),
    ENERGY_EFFICIENCY("energy_efficiency", 4, 5);

    public static final int MAX_STEP_HEIGHT_BONUS = 25;
    public static final int STEP_HEIGHT_INCREMENT = 5;
    private static final String INSTALLED = "stepforward:workbench_upgrades";
    private static final String STEP_HEIGHT_BONUS = "stepforward:step_height_bonus";

    private final String name;
    private final int bit;
    private final int installationCost;
    private final ResourceLocation itemId;
    private final ResourceLocation modifierId;
    private final ResourceLocation icon;

    KineticUpgrade(String name, int bit, int installationCost) {
        this.name = name;
        this.bit = bit;
        this.installationCost = installationCost;
        this.itemId = ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, name + "_module");
        this.modifierId = ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "workbench/" + name);
        this.icon = ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "textures/item/upgrade/" + name + ".png");
    }

    public ResourceLocation itemId() {
        return itemId;
    }

    public ResourceLocation icon() {
        return icon;
    }

    public Component displayName() {
        return Component.translatable("upgrade.stepforward." + name);
    }

    public Component description() {
        return Component.translatable("upgrade.stepforward." + name + ".effect");
    }

    public int installationCost() {
        return installationCost;
    }

    public Item createModule() {
        return new UpgradeModuleItem(this);
    }

    ItemStack moduleStack() {
        return new ItemStack(BuiltInRegistries.ITEM.get(itemId));
    }

    public static KineticUpgrade fromModule(ItemStack stack) {
        return stack.getItem() instanceof UpgradeModuleItem module ? module.upgrade() : null;
    }

    public static boolean supports(ItemStack stack) {
        return stack.getItem() instanceof KineticBootsItem;
    }

    public boolean isInstalled(ItemStack stack) {
        if (!supports(stack)) {
            return false;
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && (data.copyTag().getInt(INSTALLED) & bit) != 0;
    }

    public static int stepHeightBonus(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (!supports(stack) || data == null) {
            return -1;
        }
        var tag = data.copyTag();
        if ((tag.getInt(INSTALLED) & STEP_HEIGHT.bit) == 0) {
            return -1;
        }
        int bonus = tag.contains(STEP_HEIGHT_BONUS, Tag.TAG_INT) ? tag.getInt(STEP_HEIGHT_BONUS) : MAX_STEP_HEIGHT_BONUS;
        return validStepHeightBonus(bonus) ? bonus : MAX_STEP_HEIGHT_BONUS;
    }

    public static String formatStepHeightBonus(int bonus) {
        return String.format(Locale.ROOT, "+%.2f", bonus / 100.0);
    }

    static boolean validStepHeightBonus(int bonus) {
        return bonus >= 0 && bonus <= MAX_STEP_HEIGHT_BONUS && bonus % STEP_HEIGHT_INCREMENT == 0;
    }

    static ItemStack calibrateStepHeight(ItemStack boots, int bonus) {
        ItemStack updated = boots.copy();
        CustomData.update(DataComponents.CUSTOM_DATA, updated, tag -> {
            if (bonus == MAX_STEP_HEIGHT_BONUS) {
                tag.remove(STEP_HEIGHT_BONUS);
            } else {
                tag.putInt(STEP_HEIGHT_BONUS, bonus);
            }
        });
        STEP_HEIGHT.changeAttribute(updated, true, Attributes.STEP_HEIGHT, AttributeModifier.Operation.ADD_VALUE, bonus / 100.0);
        return updated;
    }

    ItemStack change(ItemStack stack, boolean install) {
        ItemStack updated = stack.copy();
        CustomData.update(DataComponents.CUSTOM_DATA, updated, tag -> {
            int prior = tag.getInt(INSTALLED);
            int flags = install ? prior | bit : prior & ~bit;
            if (flags == 0) {
                tag.remove(INSTALLED);
            } else {
                tag.putInt(INSTALLED, flags);
            }
            if (this == STEP_HEIGHT) {
                tag.remove(STEP_HEIGHT_BONUS);
            }
        });

        switch (this) {
            case STEP_HEIGHT -> changeAttribute(updated, install, Attributes.STEP_HEIGHT, AttributeModifier.Operation.ADD_VALUE,
                MAX_STEP_HEIGHT_BONUS / 100.0);
            case IMPACT_ABSORPTION -> changeAttribute(updated, install, Attributes.FALL_DAMAGE_MULTIPLIER,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, -0.20);
            case ENERGY_EFFICIENCY -> { }
        }
        return updated;
    }

    private void changeAttribute(ItemStack stack, boolean install, Holder<Attribute> attribute,
                                 AttributeModifier.Operation operation, double amount) {
        ItemAttributeModifiers current = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        if (install) {
            ItemAttributeModifiers effective = current.modifiers().isEmpty()
                ? stack.getItem().getDefaultAttributeModifiers().withTooltip(current.showInTooltip()) : current;
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS, effective.withModifierAdded(attribute,
                new AttributeModifier(modifierId, amount, operation), EquipmentSlotGroup.FEET));
            return;
        }
        var remaining = current.modifiers().stream()
            .filter(entry -> !(entry.attribute().equals(attribute) && entry.modifier().id().equals(modifierId)))
            .toList();
        var updated = new ItemAttributeModifiers(remaining, current.showInTooltip());
        var defaults = stack.getItem().getDefaultAttributeModifiers();
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, updated.equals(defaults) ? ItemAttributeModifiers.EMPTY : updated);
    }
}
