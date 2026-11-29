package io.github.gwsheridan.stepforward.fabric;

import dev.emi.trinkets.api.TrinketsApi;
import io.github.gwsheridan.stepforward.minecraft.equipment.EquippedCore;
import net.minecraft.server.level.ServerPlayer;

final class TrinketsCore {
    private TrinketsCore() {}

    static EquippedCore.Slot find(ServerPlayer player) {
        var inventory = TrinketsApi.getTrinketComponent(player)
            .map(trinkets -> trinkets.getInventory().get("chest"))
            .map(chest -> chest.get("necklace")).orElse(null);
        if (inventory == null) {
            return null;
        }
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
