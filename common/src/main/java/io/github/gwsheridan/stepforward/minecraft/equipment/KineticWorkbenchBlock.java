package io.github.gwsheridan.stepforward.minecraft.equipment;

import com.mojang.serialization.MapCodec;
import io.github.gwsheridan.stepforward.minecraft.StepServer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

final class KineticWorkbenchBlock extends HorizontalDirectionalBlock {
    private static final MapCodec<KineticWorkbenchBlock> CODEC = simpleCodec(KineticWorkbenchBlock::new);

    KineticWorkbenchBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.LIT, false));
    }

    @Override
    protected MapCodec<KineticWorkbenchBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BlockStateProperties.LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos position, Player player,
                                               BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            if (!StepServer.configuredSettings(serverPlayer.server).workbenchEnabled()) {
                player.displayClientMessage(Component.translatable("workbench.stepforward.disabled"), true);
                return InteractionResult.CONSUME;
            }
            player.openMenu(new SimpleMenuProvider(
                (id, inventory, owner) -> new WorkbenchMenu(id, inventory, ContainerLevelAccess.create(level, position)),
                Component.translatable("block.stepforward.kinetic_workbench")));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    void pulse(Level level, BlockPos position) {
        if (!level.getBlockState(position).getValue(BlockStateProperties.LIT)) {
            level.setBlock(position, level.getBlockState(position).setValue(BlockStateProperties.LIT, true), Block.UPDATE_CLIENTS);
            level.scheduleTick(position, this, 40);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos position, RandomSource random) {
        level.setBlock(position, state.setValue(BlockStateProperties.LIT, false), Block.UPDATE_CLIENTS);
    }
}
