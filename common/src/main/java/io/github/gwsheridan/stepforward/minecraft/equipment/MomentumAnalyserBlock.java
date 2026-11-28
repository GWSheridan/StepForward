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

final class MomentumAnalyserBlock extends KineticStationBlock {
    private static final MapCodec<MomentumAnalyserBlock> CODEC = simpleCodec(MomentumAnalyserBlock::new);

    MomentumAnalyserBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<MomentumAnalyserBlock> codec() {
        return CODEC;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos position, Player player,
                                               BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            if (!canOpen(serverPlayer, Feature.ANALYSER, "block.stepforward.momentum_analyser")) {
                return InteractionResult.CONSUME;
            }
            serverPlayer.openMenu(new SimpleMenuProvider(
                (id, inventory, owner) -> new AnalyserMenu(id, inventory, ContainerLevelAccess.create(level, position)),
                Component.translatable("block.stepforward.momentum_analyser")));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
