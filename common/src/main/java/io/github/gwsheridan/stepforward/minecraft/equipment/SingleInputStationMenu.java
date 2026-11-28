package io.github.gwsheridan.stepforward.minecraft.equipment;

import java.util.function.Predicate;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

abstract class SingleInputStationMenu extends AbstractContainerMenu {
    static final int INPUT = 0;
    private static final int PLAYER_START = 1;
    private static final int HOTBAR_START = PLAYER_START + 27;
    private static final int PLAYER_END = HOTBAR_START + 9;

    private final SimpleContainer input = new SimpleContainer(1);
    protected final ContainerLevelAccess access;
    protected final Player owner;

    SingleInputStationMenu(MenuType<?> type, int id, Inventory inventory, ContainerLevelAccess access,
                           Predicate<ItemStack> accepts) {
        super(type, id);
        this.access = access;
        owner = inventory.player;
        addSlot(new Slot(input, INPUT, 29, 47) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return accepts.test(stack);
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 38 + col * 18, 119 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 38 + col * 18, 177));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved;
        if (index == INPUT) {
            moved = moveItemStackTo(stack, PLAYER_START, PLAYER_END, true);
        } else if (getSlot(INPUT).mayPlace(stack)) {
            moved = moveItemStackTo(stack, INPUT, INPUT + 1, false);
        } else if (index < HOTBAR_START) {
            moved = moveItemStackTo(stack, HOTBAR_START, PLAYER_END, false);
        } else {
            moved = moveItemStackTo(stack, PLAYER_START, HOTBAR_START, false);
        }
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return before;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        access.execute((level, position) -> clearContainer(player, input));
    }
}
