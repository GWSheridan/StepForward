package io.github.gwsheridan.stepforward.neoforge;

import io.github.gwsheridan.stepforward.minecraft.equipment.KineticChargerEntity;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.IEnergyStorage;

record NeoForgeChargerEnergy(KineticChargerEntity charger) implements IEnergyStorage {
    static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, BuiltInRegistries.BLOCK_ENTITY_TYPE.get(StepEquipment.CHARGER),
            (entity, side) -> new NeoForgeChargerEnergy((KineticChargerEntity) entity));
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
