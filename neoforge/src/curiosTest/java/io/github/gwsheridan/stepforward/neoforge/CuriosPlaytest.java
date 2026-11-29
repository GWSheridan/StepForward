package io.github.gwsheridan.stepforward.neoforge;

import io.github.gwsheridan.stepforward.minecraft.EquippedCorePlaytest;
import io.github.gwsheridan.stepforward.minecraft.equipment.EquippedCore;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.ICuriosMenu;
import top.theillusivec4.curios.common.network.client.CPacketOpenCurios;

public final class CuriosPlaytest extends EquippedCorePlaytest {
    public CuriosPlaytest(Minecraft game) {
        super(game, "curios", "charm");
    }

    @Override
    protected void validateSlot(ServerPlayer player, ItemStack core) {
        var stacks = CuriosApi.getCuriosInventory(player).orElseThrow().getStacksHandler(EquippedCore.CHARM)
            .orElseThrow().getStacks();
        require(stacks.getSlots() == 1 && stacks.isItemValid(0, core), "Curios accepts a Core in the default Charm slot");
    }

    @Override
    protected ItemStack equipped(Player player) {
        return CuriosApi.getCuriosInventory(player).flatMap(inventory -> inventory.findCurio(EquippedCore.CHARM, 0))
            .map(result -> result.stack()).orElse(ItemStack.EMPTY);
    }

    @Override
    protected boolean isEquipmentMenu(AbstractContainerMenu menu) {
        return menu instanceof ICuriosMenu;
    }

    @Override
    protected void openEquipment(Minecraft game) {
        PacketDistributor.sendToServer(new CPacketOpenCurios(ItemStack.EMPTY));
    }
}
