package io.github.gwsheridan.stepforward.minecraft;

import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;

public final class ExternalEnergyPlaytest extends ExternalChargerPlaytest {
    public ExternalEnergyPlaytest(Minecraft game) {
        super(game);
    }

    @Override
    protected Port port(ServerLevel level, BlockPos position, Direction side) {
        var entity = Objects.requireNonNull(level.getBlockEntity(position));
        return new NativePort(entity.getCapability(ForgeCapabilities.ENERGY, side).orElseThrow(IllegalStateException::new));
    }

    private record NativePort(IEnergyStorage storage) implements Port {
        @Override public boolean accepts() { return storage.canReceive(); }
        @Override public long stored() { return storage.getEnergyStored(); }
        @Override public long capacity() { return storage.getMaxEnergyStored(); }
        @Override public int offer(int offered, boolean simulate) { return storage.receiveEnergy(offered, simulate); }
        @Override public boolean blocksExtraction() { return !storage.canExtract() && storage.extractEnergy(100, false) == 0; }
    }
}
