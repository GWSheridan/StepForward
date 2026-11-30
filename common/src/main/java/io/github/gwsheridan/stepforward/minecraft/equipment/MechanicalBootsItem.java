package io.github.gwsheridan.stepforward.minecraft.equipment;

import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;

final class MechanicalBootsItem extends ArmorItem {
    static final ResourceLocation PADDED_SOLES =
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "padded_soles");

    private static final double FALL_DAMAGE_REDUCTION = 0.15;

    MechanicalBootsItem(Holder<ArmorMaterial> material) {
        super(material, Type.BOOTS, new Properties().durability(Type.BOOTS.getDurability(12)));
    }

    static boolean hasPaddedSoles(ItemStack boots) {
        return boots.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
            .modifiers().stream().anyMatch(entry -> entry.attribute().equals(Attributes.FALL_DAMAGE_MULTIPLIER)
                && entry.modifier().id().equals(PADDED_SOLES) && entry.slot() == EquipmentSlotGroup.FEET);
    }

    static ItemStack addPaddedSoles(ItemStack boots) {
        ItemStack result = boots.copyWithCount(1);
        var modifiers = boots.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        if (modifiers.modifiers().isEmpty()) {
            modifiers = boots.getItem().getDefaultAttributeModifiers().withTooltip(modifiers.showInTooltip());
        }
        result.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers.withModifierAdded(Attributes.FALL_DAMAGE_MULTIPLIER,
            new AttributeModifier(PADDED_SOLES, -FALL_DAMAGE_REDUCTION, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
            EquipmentSlotGroup.FEET));
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        if (hasPaddedSoles(stack)) {
            tooltip.add(Component.translatable("item.stepforward.mechanical_boots.padded"));
        }
    }
}
