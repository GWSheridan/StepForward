package io.github.gwsheridan.stepforward.minecraft.equipment;

import io.github.gwsheridan.stepforward.minecraft.KineticEnergy;
import io.github.gwsheridan.stepforward.minecraft.StepPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class ChargerMenu extends AbstractContainerMenu {
    public static final MenuType<ChargerMenu> TYPE = new MenuType<>(ChargerMenu::new, FeatureFlags.DEFAULT_FLAGS);
    public static final int CHARGE = 0;
    public static final int CORE = 0;
    public static final int CAPACITY_UNITS = KineticCoreItem.CAPACITY;
    private static final int PLAYER_START = 1;
    private static final int HOTBAR_START = PLAYER_START + 27;
    private static final int PLAYER_END = HOTBAR_START + 9;
    // The vanilla menu data packet carries a short. Transfer amounts fit in its unsigned range.
    private static final int ENERGY_DISABLED = 0xffff;

    private final SimpleContainer core = new SimpleContainer(1);
    private final DataSlot transferable = DataSlot.standalone();
    private final ContainerLevelAccess access;
    private final Player owner;

    private ChargerMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    ChargerMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(TYPE, id);
        this.access = access;
        this.owner = inventory.player;
        addSlot(new Slot(core, CORE, 29, 47) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof KineticCoreItem;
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
        addDataSlot(transferable);
        updateTransferable();
    }

    public int transferableUnits() {
        int units = transferable.get() & 0xffff;
        return units == ENERGY_DISABLED ? -1 : units;
    }

    public int coreCharge() {
        return KineticCoreItem.charge(core.getItem(CORE));
    }

    public static String formatCharge(int units) {
        return KineticCoreItem.format(units);
    }

    @Override
    public void broadcastChanges() {
        updateTransferable();
        super.broadcastChanges();
    }

    private void updateTransferable() {
        if (owner instanceof ServerPlayer player) {
            var policy = KineticEnergy.policy(player);
            var energy = ((StepPlayer) player).stepforward$energy();
            int spendable = Math.max(0, Math.min(energy.units(), policy.capacityUnits()) - policy.reserveUnits());
            transferable.set(policy.enabled() ? Math.min(spendable, CAPACITY_UNITS - coreCharge()) : ENERGY_DISABLED);
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, BuiltInRegistries.BLOCK.get(StepEquipment.CHARGER));
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button != CHARGE || player != owner || !(player instanceof ServerPlayer serverPlayer)
            || player.containerMenu != this || !player.isAlive() || player.isSpectator() || !stillValid(player)) {
            return false;
        }
        ItemStack stack = core.getItem(CORE);
        if (!(stack.getItem() instanceof KineticCoreItem) || stack.getCount() != 1) {
            return false;
        }
        var energy = ((StepPlayer) serverPlayer).stepforward$energy();
        if (KineticCoreItem.chargeFromPlayer(stack, energy, KineticEnergy.policy(serverPlayer), CAPACITY_UNITS) > 0) {
            core.setChanged();
            access.execute((level, position) -> {
                var state = level.getBlockState(position);
                if (state.getBlock() instanceof KineticChargerBlock charger) {
                    charger.pulse(level, position, state);
                }
            });
        }
        broadcastChanges();
        return true;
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
        if (index == CORE) {
            moved = moveItemStackTo(stack, PLAYER_START, PLAYER_END, true);
        } else if (getSlot(CORE).mayPlace(stack)) {
            moved = moveItemStackTo(stack, CORE, CORE + 1, false);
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
        access.execute((level, position) -> clearContainer(player, core));
    }
}
