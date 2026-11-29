package io.github.gwsheridan.stepforward.minecraft;

import dev.emi.trinkets.TrinketSlot;
import dev.emi.trinkets.api.SlotReference;
import dev.emi.trinkets.api.TrinketInventory;
import dev.emi.trinkets.api.TrinketsApi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;

public final class TrinketsPlaytest extends EquippedCorePlaytest {
    public TrinketsPlaytest(Minecraft game) {
        super(game, "trinkets", "necklace");
    }

    @Override
    protected void validateSlot(ServerPlayer player, ItemStack core) {
        var inventory = necklace(player);
        require(inventory != null && inventory.getContainerSize() == 1
            && TrinketSlot.canInsert(core, new SlotReference(inventory, 0), player),
            "Trinkets accepts a Core in the Necklace slot");
    }

    @Override
    protected ItemStack equipped(Player player) {
        var inventory = necklace(player);
        return inventory == null || inventory.getContainerSize() == 0 ? ItemStack.EMPTY : inventory.getItem(0);
    }

    @Override
    protected boolean isEquipmentMenu(AbstractContainerMenu menu) {
        return menu instanceof InventoryMenu;
    }

    @Override
    protected void openEquipment(Minecraft game) {
        game.setScreen(new InventoryScreen(game.player));
    }

    static TrinketInventory necklace(Player player) {
        return TrinketsApi.getTrinketComponent(player).map(component -> component.getInventory().get("chest"))
            .map(chest -> chest.get("necklace")).orElse(null);
    }
}
