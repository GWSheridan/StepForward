package io.github.gwsheridan.stepforward.neoforge;

import io.github.gwsheridan.stepforward.minecraft.equipment.EquippedCore;
import net.minecraft.server.level.ServerPlayer;
import top.theillusivec4.curios.api.CuriosApi;

final class CuriosCore {
    private CuriosCore() {}

    static EquippedCore.Slot find(ServerPlayer player) {
        var inventory = CuriosApi.getCuriosInventory(player).orElse(null);
        String charmSlot = EquippedCore.CHARM;
        var charm = inventory == null ? null : inventory.getStacksHandler(charmSlot).orElse(null);
        if (charm == null) {
            return null;
        }
        var stacks = charm.getStacks();
        for (int index = 0; index < stacks.getSlots(); index++) {
            var stack = stacks.getStackInSlot(index);
            if (EquippedCore.isCore(stack) && inventory.isSlotActive(charmSlot, index)) {
                int slot = index;
                return new EquippedCore.Slot(stack, updated -> inventory.setEquippedCurio(charmSlot, slot, updated));
            }
        }
        return null;
    }
}
