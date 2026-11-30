package io.github.gwsheridan.stepforward.minecraft.equipment;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class KineticGear {
    private KineticGear() {}

    public static void suppressBoots(ServerPlayer player) {
        remove(player, Attributes.STEP_HEIGHT, KineticBootsItem.STEP_HEIGHT);
        remove(player, Attributes.STEP_HEIGHT, KineticUpgrade.STEP_HEIGHT.modifierId());
        remove(player, Attributes.SAFE_FALL_DISTANCE, KineticBootsItem.FALL_RESISTANCE);
        remove(player, Attributes.FALL_DAMAGE_MULTIPLIER, KineticUpgrade.IMPACT_ABSORPTION.modifierId());
        remove(player, Attributes.FALL_DAMAGE_MULTIPLIER, MechanicalBootsItem.PADDED_SOLES);
    }

    public static void restoreBoots(ServerPlayer player) {
        var boots = player.getItemBySlot(EquipmentSlot.FEET);
        if (!KineticUpgrade.supports(boots) && !(boots.getItem() instanceof MechanicalBootsItem)) {
            return;
        }
        boots.forEachModifier(EquipmentSlot.FEET, (attribute, modifier) -> {
            ResourceLocation id = modifier.id();
            if (id.equals(KineticBootsItem.STEP_HEIGHT) || id.equals(KineticBootsItem.FALL_RESISTANCE)
                || id.equals(KineticUpgrade.STEP_HEIGHT.modifierId()) || id.equals(KineticUpgrade.IMPACT_ABSORPTION.modifierId())
                || id.equals(MechanicalBootsItem.PADDED_SOLES)) {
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
