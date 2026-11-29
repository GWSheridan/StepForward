package io.github.gwsheridan.stepforward.minecraft.equipment;

import io.github.gwsheridan.stepforward.config.ExternalEnergySettings;
import io.github.gwsheridan.stepforward.minecraft.StepServer;
import io.github.gwsheridan.stepforward.movement.ChargerEnergyBuffer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class KineticChargerEntity extends BlockEntity {
    private final ChargerEnergyBuffer buffer = new ChargerEnergyBuffer();

    public KineticChargerEntity(BlockPos position, BlockState state) {
        super(BuiltInRegistries.BLOCK_ENTITY_TYPE.get(StepEquipment.CHARGER), position, state);
    }

    public boolean acceptsExternal() {
        return inputSettings().enabled();
    }

    public int externalStored() {
        var settings = inputSettings();
        return settings.enabled() ? buffer.units() / settings.milliKePerUnit() : 0;
    }

    public int externalCapacity() {
        var settings = inputSettings();
        return settings.enabled() ? ChargerEnergyBuffer.CAPACITY / settings.milliKePerUnit() : 0;
    }

    // The loader marks the entity dirty after a successful immediate insertion or final transaction commit.
    public int receiveExternal(long offered, boolean simulate) {
        var settings = inputSettings();
        return settings.enabled() ? buffer.insert(offered, level.getGameTime(), settings, simulate) : 0;
    }

    public ChargerEnergyBuffer.State externalSnapshot() {
        return buffer.snapshot();
    }

    public void restoreExternalSnapshot(ChargerEnergyBuffer.State state) {
        buffer.restore(state);
    }

    final int transferableToCore(int stored) {
        return acceptsExternal() ? Math.min(buffer.units(), KineticCoreItem.CAPACITY - stored) : -1;
    }

    final int chargeCore(ItemStack stack) {
        int stored = KineticCoreItem.charge(stack);
        int moved = transferableToCore(stored);
        if (moved > 0 && canSpendExternal()) {
            KineticCoreItem.setCharge(stack, stored + moved);
            buffer.withdraw(moved);
            setChanged();
            return moved;
        }
        return 0;
    }

    protected boolean canSpendExternal() {
        return true;
    }

    private ExternalEnergySettings inputSettings() {
        if (!isRemoved() && level instanceof ServerLevel serverLevel && serverLevel.getServer().isSameThread()) {
            return StepServer.externalEnergy(serverLevel.getServer());
        }
        return ExternalEnergySettings.DEFAULT;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        var state = buffer.snapshot();
        tag.putInt("external_kinetic_units", state.units());
        tag.putLong("external_input_tick", state.inputTick());
        tag.putInt("external_input_this_tick", state.inputThisTick());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        buffer.load(tag.getInt("external_kinetic_units"), tag.getLong("external_input_tick"), tag.getInt("external_input_this_tick"));
    }
}
