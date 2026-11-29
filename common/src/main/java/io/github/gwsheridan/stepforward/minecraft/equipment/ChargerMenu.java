package io.github.gwsheridan.stepforward.minecraft.equipment;

import io.github.gwsheridan.stepforward.config.TechnologySettings.Feature;
import io.github.gwsheridan.stepforward.minecraft.StepServer;
import io.github.gwsheridan.stepforward.effects.KineticCue;
import io.github.gwsheridan.stepforward.minecraft.KineticCues;
import io.github.gwsheridan.stepforward.minecraft.KineticEnergy;
import io.github.gwsheridan.stepforward.minecraft.StepPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class ChargerMenu extends SingleInputStationMenu {
    public static final MenuType<ChargerMenu> TYPE = new MenuType<>(ChargerMenu::new, FeatureFlags.DEFAULT_FLAGS);
    public static final int CHARGE = 0;
    public static final int EXTERNAL_CHARGE = 1;
    public static final int CORE = INPUT;
    public static final int CAPACITY_UNITS = KineticCoreItem.CAPACITY;
    // The vanilla menu data packet carries a short. Transfer amounts fit in its unsigned range.
    private static final int ENERGY_DISABLED = 0xffff;

    private final DataSlot transferable = DataSlot.standalone();
    private final DataSlot externalTransferable = DataSlot.standalone();

    private ChargerMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    ChargerMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(TYPE, id, inventory, access, stack -> stack.getItem() instanceof KineticCoreItem);
        addDataSlot(transferable);
        addDataSlot(externalTransferable);
        externalTransferable.set(ENERGY_DISABLED);
        updateTransferable();
    }

    public int transferableUnits() {
        return readTransferable(transferable);
    }

    public int externalTransferableUnits() {
        return readTransferable(externalTransferable);
    }

    private static int readTransferable(DataSlot data) {
        int units = data.get() & 0xffff;
        return units == ENERGY_DISABLED ? -1 : units;
    }

    public int coreCharge() {
        return KineticCoreItem.charge(getSlot(CORE).getItem());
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
            int external = access.evaluate((level, position) -> level.getBlockEntity(position) instanceof KineticChargerEntity charger
                ? charger.transferableToCore(coreCharge()) : -1, -1);
            externalTransferable.set(external < 0 ? ENERGY_DISABLED : external);
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return StepServer.technologyEnabled(player, Feature.CHARGER)
            && stillValid(access, player, BuiltInRegistries.BLOCK.get(StepEquipment.CHARGER));
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if ((button != CHARGE && button != EXTERNAL_CHARGE) || player != owner || !(player instanceof ServerPlayer serverPlayer)
            || player.containerMenu != this || !player.isAlive() || player.isSpectator() || !stillValid(player)) {
            return false;
        }
        ItemStack stack = getSlot(CORE).getItem();
        if (!(stack.getItem() instanceof KineticCoreItem) || stack.getCount() != 1) {
            return false;
        }
        int moved;
        if (button == EXTERNAL_CHARGE) {
            moved = access.evaluate((level, position) -> level.getBlockEntity(position) instanceof KineticChargerEntity charger
                ? charger.chargeCore(stack) : 0, 0);
        } else {
            var energy = ((StepPlayer) serverPlayer).stepforward$energy();
            moved = KineticCoreItem.chargeFromPlayer(stack, energy, KineticEnergy.policy(serverPlayer), CAPACITY_UNITS);
        }
        if (moved > 0) {
            getSlot(CORE).setChanged();
            access.execute((level, position) -> {
                var state = level.getBlockState(position);
                if (state.getBlock() instanceof KineticChargerBlock charger) {
                    charger.pulse(level, position, state);
                    KineticCues.emit(serverPlayer, KineticCue.CHARGER, containerId, Vec3.atCenterOf(position).add(0, 0.65, 0));
                }
            });
        }
        broadcastChanges();
        return true;
    }

}
