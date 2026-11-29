package io.github.gwsheridan.stepforward.forge;

import io.github.gwsheridan.stepforward.minecraft.equipment.KineticChargerEntity;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.event.AttachCapabilitiesEvent;

record ForgeChargerEnergy(KineticChargerEntity charger) implements IEnergyStorage {
    static void attach(AttachCapabilitiesEvent<BlockEntity> event) {
        if (event.getObject() instanceof KineticChargerEntity charger) {
            LazyOptional<IEnergyStorage> port = LazyOptional.of(() -> new ForgeChargerEnergy(charger));
            event.addCapability(StepEquipment.CHARGER, new ICapabilityProvider() {
                @Override
                public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
                    return capability == ForgeCapabilities.ENERGY ? port.cast() : LazyOptional.empty();
                }
            });
            event.addListener(port::invalidate);
        }
    }

    @Override
    public int receiveEnergy(int offered, boolean simulate) {
        int accepted = charger.receiveExternal(offered, simulate);
        if (!simulate && accepted > 0) {
            charger.setChanged();
        }
        return accepted;
    }

    @Override public int extractEnergy(int amount, boolean simulate) { return 0; }
    @Override public int getEnergyStored() { return charger.externalStored(); }
    @Override public int getMaxEnergyStored() { return charger.externalCapacity(); }
    @Override public boolean canExtract() { return false; }
    @Override public boolean canReceive() { return charger.acceptsExternal(); }
}
