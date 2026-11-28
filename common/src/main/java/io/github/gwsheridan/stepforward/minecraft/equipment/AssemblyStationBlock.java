package io.github.gwsheridan.stepforward.minecraft.equipment;

import com.mojang.serialization.MapCodec;
import io.github.gwsheridan.stepforward.config.TechnologySettings.Feature;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

final class AssemblyStationBlock extends KineticStationBlock {
    private static final MapCodec<AssemblyStationBlock> CODEC = simpleCodec(AssemblyStationBlock::new);

    AssemblyStationBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<AssemblyStationBlock> codec() {
        return CODEC;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos position, Player player,
                                               BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            if (!canOpen(serverPlayer, Feature.ASSEMBLY, "block.stepforward.ascendant_assembly_station")) {
                return InteractionResult.CONSUME;
            }
            serverPlayer.openMenu(new SimpleMenuProvider(
                (id, inventory, owner) -> new AssemblyMenu(id, inventory, ContainerLevelAccess.create(level, position)),
                Component.translatable("block.stepforward.ascendant_assembly_station")));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
