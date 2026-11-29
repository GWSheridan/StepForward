package io.github.gwsheridan.stepforward.minecraft;

import io.github.gwsheridan.stepforward.minecraft.equipment.EquippedCore;
import io.wispforest.accessories.api.AccessoriesAPI;
import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.slot.SlotReference;
import io.wispforest.accessories.menu.AccessoriesMenuVariant;
import io.wispforest.accessories.menu.variants.AccessoriesMenuBase;
import io.wispforest.accessories.networking.AccessoriesNetworking;
import io.wispforest.accessories.networking.server.ScreenOpen;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

public final class AccessoriesPlaytest extends EquippedCorePlaytest {
    public AccessoriesPlaytest(Minecraft game) {
        super(game, "accessories", "charm");
    }

    @Override
    protected void validateSlot(ServerPlayer player, ItemStack core) {
        require(AccessoriesAPI.canInsertIntoSlot(core, SlotReference.of(player, EquippedCore.CHARM, 0)),
            "Accessories accepts a Core in the default Charm slot");
    }

    @Override
    protected ItemStack equipped(Player player) {
        return AccessoriesCapability.getOptionally(player).map(capability -> capability.getContainers().get(EquippedCore.CHARM))
            .map(container -> container.getAccessories().getItem(0)).orElse(ItemStack.EMPTY);
    }

    @Override
    protected boolean isEquipmentMenu(AbstractContainerMenu menu) {
        return menu instanceof AccessoriesMenuBase;
    }

    @Override
    protected void openEquipment(Minecraft game) {
        AccessoriesNetworking.sendToServer(ScreenOpen.of(false, AccessoriesMenuVariant.ORIGINAL));
    }
}
