package io.github.gwsheridan.stepforward.minecraft.equipment;

import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;

final class ProgressionBootsItem extends ArmorItem {
    static final ResourceLocation PADDED_SOLES =
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "padded_soles");
    static final ResourceLocation JUMP_SPRING =
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "jump_spring");

    private static final double FALL_DAMAGE_REDUCTION = 0.15;
    private static final double JUMP_STRENGTH_BONUS = 0.05;

    ProgressionBootsItem(Holder<ArmorMaterial> material, int durabilityMultiplier) {
        super(material, Type.BOOTS, new Properties().durability(Type.BOOTS.getDurability(durabilityMultiplier)));
    }

    static boolean isMechanical(ItemStack stack) {
        return isMaterial(stack, StepEquipment.MECHANICAL_MATERIAL);
    }

    static boolean isReinforced(ItemStack stack) {
        return isMaterial(stack, StepEquipment.REINFORCED_MATERIAL);
    }

    private static boolean isMaterial(ItemStack stack, ResourceKey<ArmorMaterial> material) {
        return stack.getItem() instanceof ProgressionBootsItem boots && boots.getMaterial().is(material);
    }

    static boolean hasPaddedSoles(ItemStack boots) {
        return hasPerk(boots, Attributes.FALL_DAMAGE_MULTIPLIER, PADDED_SOLES);
    }

    static boolean hasJumpSpring(ItemStack boots) {
        return hasPerk(boots, Attributes.JUMP_STRENGTH, JUMP_SPRING);
    }

    private static boolean hasPerk(ItemStack boots, Holder<Attribute> attribute, ResourceLocation id) {
        return boots.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
            .modifiers().stream().anyMatch(entry -> entry.matches(attribute, id) && entry.slot() == EquipmentSlotGroup.FEET);
    }

    static ItemStack addPaddedSoles(ItemStack boots) {
        return addPerk(boots, Attributes.FALL_DAMAGE_MULTIPLIER,
            new AttributeModifier(PADDED_SOLES, -FALL_DAMAGE_REDUCTION, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    static ItemStack addJumpSpring(ItemStack boots) {
        return addPerk(boots, Attributes.JUMP_STRENGTH,
            new AttributeModifier(JUMP_SPRING, JUMP_STRENGTH_BONUS, AttributeModifier.Operation.ADD_VALUE));
    }

    private static ItemStack addPerk(ItemStack boots, Holder<Attribute> attribute, AttributeModifier modifier) {
        ItemStack result = boots.copyWithCount(1);
        var modifiers = boots.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        if (modifiers.modifiers().isEmpty()) {
            modifiers = boots.getItem().getDefaultAttributeModifiers().withTooltip(modifiers.showInTooltip());
        }
        result.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers.withModifierAdded(attribute, modifier, EquipmentSlotGroup.FEET));
        return result;
    }

    static ItemStack convert(ItemStack boots, Item target) {
        ItemStack result = boots.transmuteCopy(target, 1);
        var carried = result.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (carried == null || carried.modifiers().isEmpty()) {
            return result;
        }
        var sourceDefaults = boots.getItem().getDefaultAttributeModifiers().modifiers();
        // Installed perks can store the original defaults in the stack's explicit modifier list.
        for (var entry : target.getDefaultAttributeModifiers().modifiers()) {
            var attribute = entry.attribute();
            var id = entry.modifier().id();
            var source = sourceDefaults.stream().filter(modifier -> modifier.matches(attribute, id)).findFirst();
            var saved = carried.modifiers().stream().filter(modifier -> modifier.matches(attribute, id)).findFirst();
            if (saved.equals(source) && !entry.equals(saved.orElse(null))) {
                carried = carried.withModifierAdded(attribute, entry.modifier(), entry.slot());
            }
        }
        result.set(DataComponents.ATTRIBUTE_MODIFIERS, carried);
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        if (isMechanical(stack)) {
            tooltip.add(Component.translatable("item.stepforward.mechanical_boots.reinforce"));
        } else if (isReinforced(stack)) {
            tooltip.add(Component.translatable("item.stepforward.reinforced_boots.kinetic_conversion"));
        }
        appendPerkTooltips(stack, tooltip);
    }

    static void appendPerkTooltips(ItemStack stack, List<Component> tooltip) {
        if (hasPaddedSoles(stack)) {
            tooltip.add(Component.translatable("item.stepforward.mechanical_boots.padded"));
        }
        if (hasJumpSpring(stack)) {
            tooltip.add(Component.translatable("item.stepforward.reinforced_boots.spring"));
        }
    }
}
