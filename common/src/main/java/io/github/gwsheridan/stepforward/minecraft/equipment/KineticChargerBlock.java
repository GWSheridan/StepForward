package io.github.gwsheridan.stepforward.minecraft.equipment;

import com.mojang.serialization.MapCodec;
import io.github.gwsheridan.stepforward.config.TechnologySettings.Feature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

final class KineticChargerBlock extends KineticStationBlock implements EntityBlock {
    private static final MapCodec<KineticChargerBlock> CODEC = simpleCodec(KineticChargerBlock::new);

    KineticChargerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<KineticChargerBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos position, BlockState state) {
        return BuiltInRegistries.BLOCK_ENTITY_TYPE.get(StepEquipment.CHARGER).create(position, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos position, Player player,
                                               BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            if (!canOpen(serverPlayer, Feature.CHARGER, "block.stepforward.kinetic_charger")) {
                return InteractionResult.CONSUME;
            }
            serverPlayer.openMenu(new SimpleMenuProvider(
                (id, inventory, owner) -> new ChargerMenu(id, inventory, ContainerLevelAccess.create(level, position)),
                Component.translatable("block.stepforward.kinetic_charger")));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
