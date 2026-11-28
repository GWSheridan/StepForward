package io.github.gwsheridan.stepforward.minecraft.equipment;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

final class UpgradeModuleItem extends Item {
    private final KineticUpgrade upgrade;

    UpgradeModuleItem(KineticUpgrade upgrade) {
        super(new Properties());
        this.upgrade = upgrade;
    }

    KineticUpgrade upgrade() {
        return upgrade;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(upgrade.description());
        tooltip.add(Component.translatable("item.stepforward.module.workbench"));
    }
}
