package io.github.gwsheridan.stepforward.minecraft.equipment;

import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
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
    STEP_HEIGHT("step_height", 1, 4, 0.25),
    IMPACT_ABSORPTION("impact_absorption", 2, 3, -0.20),
    ENERGY_EFFICIENCY("energy_efficiency", 4, 5, 0.0);

    private static final String INSTALLED = "stepforward:workbench_upgrades";

    private final String name;
    private final int bit;
    private final int installationCost;
    private final double modifierAmount;
    private final ResourceLocation itemId;
    private final ResourceLocation modifierId;
    private final ResourceLocation icon;

    KineticUpgrade(String name, int bit, int installationCost, double modifierAmount) {
        this.name = name;
        this.bit = bit;
        this.installationCost = installationCost;
        this.modifierAmount = modifierAmount;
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
        });

        switch (this) {
            case STEP_HEIGHT -> changeAttribute(updated, install, Attributes.STEP_HEIGHT, AttributeModifier.Operation.ADD_VALUE);
            case IMPACT_ABSORPTION -> changeAttribute(updated, install, Attributes.FALL_DAMAGE_MULTIPLIER,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
            case ENERGY_EFFICIENCY -> { }
        }
        return updated;
    }

    private void changeAttribute(ItemStack stack, boolean install, Holder<Attribute> attribute,
                                 AttributeModifier.Operation operation) {
        ItemAttributeModifiers current = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        if (install) {
            ItemAttributeModifiers effective = current.modifiers().isEmpty()
                ? stack.getItem().getDefaultAttributeModifiers().withTooltip(current.showInTooltip()) : current;
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS, effective.withModifierAdded(attribute,
                new AttributeModifier(modifierId, modifierAmount, operation), EquipmentSlotGroup.FEET));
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
