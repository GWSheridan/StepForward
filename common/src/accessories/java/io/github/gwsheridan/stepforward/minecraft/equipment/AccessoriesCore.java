package io.github.gwsheridan.stepforward.minecraft.equipment;

import io.wispforest.accessories.api.AccessoriesCapability;
import net.minecraft.server.level.ServerPlayer;

public final class AccessoriesCore {
    private AccessoriesCore() {}

    public static EquippedCore.Slot find(ServerPlayer player) {
        var capability = AccessoriesCapability.get(player);
        var charm = capability == null ? null : capability.getContainers().get(EquippedCore.CHARM);
        if (charm == null) {
            return null;
        }
        var inventory = charm.getAccessories();
        for (int index = 0; index < inventory.getContainerSize(); index++) {
            var stack = inventory.getItem(index);
            if (EquippedCore.isCore(stack)) {
                int slot = index;
                return new EquippedCore.Slot(stack, updated -> inventory.setItem(slot, updated));
            }
        }
        return null;
    }
}
