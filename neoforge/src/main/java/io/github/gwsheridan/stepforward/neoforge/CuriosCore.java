package io.github.gwsheridan.stepforward.neoforge;

import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import io.github.gwsheridan.stepforward.minecraft.equipment.KineticCoreItem;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import top.theillusivec4.curios.api.CuriosApi;

final class CuriosCore {
    static final String SLOT = "charm";

    private CuriosCore() {}

    static void registerPayload(RegisterPayloadHandlersEvent event) {
        event.registrar(Integer.toString(StepNetwork.PROTOCOL)).optional()
            .playToServer(Intent.TYPE, Intent.CODEC, (intent, context) -> {
                if (context.player() instanceof ServerPlayer player && player.isAlive() && !player.isSpectator()) {
                    transfer(player, intent.charge());
                }
            });
    }

    private static void transfer(ServerPlayer player, boolean charge) {
        var inventory = CuriosApi.getCuriosInventory(player).orElse(null);
        var charm = inventory == null ? null : inventory.getStacksHandler(SLOT).orElse(null);
        if (charm != null) {
            var stacks = charm.getStacks();
            for (int index = 0; index < stacks.getSlots(); index++) {
                var stored = stacks.getStackInSlot(index);
                if (stored.getCount() != 1 || !(stored.getItem() instanceof KineticCoreItem core)
                    || !inventory.isSlotActive(SLOT, index)) {
                    continue;
                }
                if (!player.getCooldowns().isOnCooldown(core)) {
                    var updated = stored.copy();
                    if (core.transfer(player, updated, charge)) {
                        inventory.setEquippedCurio(SLOT, index, updated);
                    }
                }
                return;
            }
        }
        player.displayClientMessage(Component.translatable("item.stepforward.kinetic_core.curios_missing"), true);
    }

    record Intent(boolean charge) implements CustomPacketPayload {
        static final Type<Intent> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "curios_core"));
        static final StreamCodec<RegistryFriendlyByteBuf, Intent> CODEC =
            StreamCodec.composite(ByteBufCodecs.BOOL, Intent::charge, Intent::new);

        @Override
        public Type<Intent> type() {
            return TYPE;
        }
    }
}
