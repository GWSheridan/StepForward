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

final class KineticWorkbenchBlock extends KineticStationBlock {
    private static final MapCodec<KineticWorkbenchBlock> CODEC = simpleCodec(KineticWorkbenchBlock::new);

    KineticWorkbenchBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<KineticWorkbenchBlock> codec() {
        return CODEC;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos position, Player player,
                                               BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            if (!canOpen(serverPlayer, Feature.WORKBENCH, "block.stepforward.kinetic_workbench")) {
                return InteractionResult.CONSUME;
            }
            player.openMenu(new SimpleMenuProvider(
                (id, inventory, owner) -> new WorkbenchMenu(id, inventory, ContainerLevelAccess.create(level, position)),
                Component.translatable("block.stepforward.kinetic_workbench")));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

}
