package io.github.gwsheridan.stepforward.fabric;

import io.github.gwsheridan.stepforward.minecraft.equipment.KineticChargerEntity;
import io.github.gwsheridan.stepforward.movement.ChargerEnergyBuffer;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import team.reborn.energy.api.EnergyStorage;

final class FabricChargerEnergy extends KineticChargerEntity {
    private final Input input = new Input();

    FabricChargerEnergy(BlockPos position, BlockState state) {
        super(position, state);
    }

    static void register(BlockEntityType<KineticChargerEntity> type) {
        EnergyStorage.SIDED.registerForBlockEntity((charger, side) -> ((FabricChargerEnergy) charger).input, type);
    }

    @Override
    protected boolean canSpendExternal() {
        return !Transaction.isOpen();
    }

    private final class Input extends SnapshotParticipant<ChargerEnergyBuffer.State> implements EnergyStorage {
        @Override
        public long insert(long offered, TransactionContext transaction) {
            int accepted = receiveExternal(offered, true);
            if (accepted > 0) {
                updateSnapshots(transaction);
                return receiveExternal(accepted, false);
            }
            return 0;
        }

        @Override public long extract(long amount, TransactionContext transaction) { return 0; }
        @Override public long getAmount() { return externalStored(); }
        @Override public long getCapacity() { return externalCapacity(); }
        @Override public boolean supportsExtraction() { return false; }
        @Override public boolean supportsInsertion() { return acceptsExternal(); }
        @Override protected ChargerEnergyBuffer.State createSnapshot() { return externalSnapshot(); }
        @Override protected void readSnapshot(ChargerEnergyBuffer.State state) { restoreExternalSnapshot(state); }
        @Override protected void onFinalCommit() { setChanged(); }
    }
}
