package io.github.gwsheridan.stepforward.minecraft;

import java.util.Objects;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import team.reborn.energy.api.EnergyStorage;

public final class ExternalEnergyPlaytest extends ExternalChargerPlaytest {
    public ExternalEnergyPlaytest(Minecraft game) {
        super(game);
    }

    @Override
    protected Port port(ServerLevel level, BlockPos position, Direction side) {
        return new NativePort(storage(level, position, side));
    }

    @Override
    protected void verifyRollback(ServerLevel level, BlockPos position) {
        var north = storage(level, position, Direction.NORTH);
        var south = storage(level, position, Direction.SOUTH);
        try (var outer = Transaction.openOuter()) {
            ChargerPlaytest.require(north.insert(6, outer) == 6, "outer transaction credits energy once");
            try (var nested = outer.openNested()) {
                ChargerPlaytest.require(south.insert(8, nested) == 4, "nested transaction shares the same budget");
            }
            ChargerPlaytest.require(north.getAmount() == 6, "nested abort restored the staged buffer");
            try (var nested = outer.openNested()) {
                ChargerPlaytest.require(south.insert(4, nested) == 4, "nested abort restored the tick budget");
                nested.commit();
            }
        }
        ChargerPlaytest.require(south.getAmount() == 0, "outer abort also reverted the nested commit");
        System.out.println("STEP_FORWARD_TEST PASS external_charger_fabric_nested_rollback");
    }

    private static EnergyStorage storage(ServerLevel level, BlockPos position, Direction side) {
        return Objects.requireNonNull(EnergyStorage.SIDED.find(level, position, side));
    }

    private record NativePort(EnergyStorage storage) implements Port {
        @Override public boolean accepts() { return storage.supportsInsertion(); }
        @Override public long stored() { return storage.getAmount(); }
        @Override public long capacity() { return storage.getCapacity(); }

        @Override
        public int offer(int offered, boolean simulate) {
            try (var transaction = Transaction.openOuter()) {
                int accepted = Math.toIntExact(storage.insert(offered, transaction));
                if (!simulate) {
                    transaction.commit();
                }
                return accepted;
            }
        }

        @Override
        public boolean blocksExtraction() {
            try (var transaction = Transaction.openOuter()) {
                return !storage.supportsExtraction() && storage.extract(100, transaction) == 0;
            }
        }
    }
}
