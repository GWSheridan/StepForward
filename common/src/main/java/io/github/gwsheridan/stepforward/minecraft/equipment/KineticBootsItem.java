package io.github.gwsheridan.stepforward.minecraft.equipment;

import com.google.common.base.Suppliers;
import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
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

final class KineticBootsItem extends ArmorItem {
    static final ResourceLocation STEP_HEIGHT =
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "kinetic_boots_step_height");
    static final ResourceLocation FALL_RESISTANCE =
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "fall_resistance");

    private final Supplier<ItemAttributeModifiers> kineticAttributes = Suppliers.memoize(() ->
        super.getDefaultAttributeModifiers()
            .withModifierAdded(Attributes.STEP_HEIGHT, new AttributeModifier(STEP_HEIGHT, 0.9,
                AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.FEET)
            .withModifierAdded(Attributes.SAFE_FALL_DISTANCE, new AttributeModifier(FALL_RESISTANCE, 0.75,
                AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.FEET));

    KineticBootsItem(Holder<ArmorMaterial> material, int durabilityMultiplier) {
        super(material, Type.BOOTS, new Properties().durability(Type.BOOTS.getDurability(durabilityMultiplier)));
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers() {
        return kineticAttributes.get();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        if (KineticGear.hasAerialPerks(stack)) {
            tooltip.add(Component.translatable("item.stepforward.quantum_boots.steering"));
            tooltip.add(Component.translatable("item.stepforward.quantum_boots.efficiency"));
            tooltip.add(Component.translatable(KineticGear.isAscendantBoots(stack)
                ? "item.stepforward.ascendant_boots.recovery" : "item.stepforward.quantum_boots.ascendant_upgrade"));
        } else {
            tooltip.add(Component.translatable("item.stepforward.kinetic_boots.quantum_conversion"));
        }
        ProgressionBootsItem.appendPerkTooltips(stack, tooltip);
        for (KineticUpgrade upgrade : KineticUpgrade.values()) {
            if (upgrade.isInstalled(stack)) {
                Component effect = upgrade.description(upgrade == KineticUpgrade.STEP_HEIGHT
                    ? KineticUpgrade.stepHeightBonus(stack) : upgrade.installedStrength(stack));
                tooltip.add(Component.translatable("item.stepforward.module.installed", upgrade.displayName(), effect));
            }
        }
    }
}
