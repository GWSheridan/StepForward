package io.github.gwsheridan.stepforward.minecraft.equipment;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

public final class KineticGear {
    private KineticGear() {}

    public static boolean isQuantumBoots(ItemStack stack) {
        return stack.getItem() instanceof KineticBootsItem boots && boots.getMaterial().is(StepEquipment.QUANTUM_MATERIAL);
    }

    public static boolean isAscendantBoots(ItemStack stack) {
        return stack.getItem() instanceof KineticBootsItem boots
            && boots.getMaterial().is(StepEquipment.ASCENDANT_BOOTS_MATERIAL);
    }

    public static boolean hasAerialPerks(ItemStack stack) {
        return isQuantumBoots(stack) || isAscendantBoots(stack);
    }

    public static boolean isAscendantLeggings(ItemStack stack) {
        return stack.getItem() instanceof AscendantLeggingsItem;
    }

    public static boolean isAscendantHelmet(ItemStack stack) {
        return stack.getItem() instanceof AscendantHelmetItem;
    }

    public static boolean wearsFullAscendantSet(Player player) {
        return isAscendantBoots(player.getItemBySlot(EquipmentSlot.FEET))
            && isAscendantLeggings(player.getItemBySlot(EquipmentSlot.LEGS))
            && isAscendantHelmet(player.getItemBySlot(EquipmentSlot.HEAD))
            && player.getItemBySlot(EquipmentSlot.CHEST).is(BuiltInRegistries.ITEM.get(StepEquipment.CHESTPLATE));
    }

    public static void suppressBoots(ServerPlayer player) {
        remove(player, Attributes.STEP_HEIGHT, KineticBootsItem.STEP_HEIGHT);
        remove(player, Attributes.STEP_HEIGHT, KineticUpgrade.STEP_HEIGHT.modifierId());
        remove(player, Attributes.SAFE_FALL_DISTANCE, KineticBootsItem.FALL_RESISTANCE);
        remove(player, Attributes.FALL_DAMAGE_MULTIPLIER, KineticUpgrade.IMPACT_ABSORPTION.modifierId());
        remove(player, Attributes.FALL_DAMAGE_MULTIPLIER, ProgressionBootsItem.PADDED_SOLES);
        remove(player, Attributes.JUMP_STRENGTH, ProgressionBootsItem.JUMP_SPRING);
    }

    public static void restoreBoots(ServerPlayer player) {
        var boots = player.getItemBySlot(EquipmentSlot.FEET);
        if (!KineticUpgrade.supports(boots) && !(boots.getItem() instanceof ProgressionBootsItem)) {
            return;
        }
        boots.forEachModifier(EquipmentSlot.FEET, (attribute, modifier) -> {
            ResourceLocation id = modifier.id();
            if (id.equals(KineticBootsItem.STEP_HEIGHT) || id.equals(KineticBootsItem.FALL_RESISTANCE)
                || id.equals(KineticUpgrade.STEP_HEIGHT.modifierId()) || id.equals(KineticUpgrade.IMPACT_ABSORPTION.modifierId())
                || id.equals(ProgressionBootsItem.PADDED_SOLES) || id.equals(ProgressionBootsItem.JUMP_SPRING)) {
                var instance = player.getAttribute(attribute);
                if (instance != null) {
                    instance.addOrUpdateTransientModifier(modifier);
                }
            }
        });
    }

    private static void remove(ServerPlayer player, Holder<Attribute> attribute, ResourceLocation id) {
        var instance = player.getAttribute(attribute);
        if (instance != null && instance.getModifier(id) != null) {
            instance.removeModifier(id);
        }
    }
}
