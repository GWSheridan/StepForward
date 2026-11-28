package io.github.gwsheridan.stepforward.neoforge;

import io.github.gwsheridan.stepforward.minecraft.StepAssist;
import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import io.github.gwsheridan.stepforward.minecraft.StepServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(StepNetwork.MOD_ID)
public final class StepForwardNeoForge {
    public StepForwardNeoForge(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
            .playToClient(StepNetwork.Policy.TYPE, StepNetwork.Policy.CODEC,
                (policy, context) -> StepAssist.accept(policy)));
        IEventBus events = NeoForge.EVENT_BUS;
        events.addListener((ServerAboutToStartEvent event) -> StepServer.start(event.getServer()));
        events.addListener((ServerStoppedEvent event) -> StepServer.stop(event.getServer()));
        events.addListener((RegisterCommandsEvent event) ->
            StepServer.registerCommands(event.getDispatcher(), PacketDistributor::sendToPlayer,
                id -> ModList.get().getModContainerById(id).map(mod -> mod.getModInfo().getVersion().toString())));
        events.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                StepServer.sync(player, PacketDistributor::sendToPlayer);
            }
        });
    }
}
