package io.github.gwsheridan.stepforward.minecraft.equipment;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

final class AscendantLeggingsItem extends ArmorItem {
    AscendantLeggingsItem(Holder<ArmorMaterial> material) {
        super(material, Type.LEGGINGS, new Properties().durability(Type.LEGGINGS.getDurability(34)));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("item.stepforward.ascendant_leggings.acceleration"));
    }
}
