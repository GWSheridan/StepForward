package io.github.gwsheridan.stepforward.forge;

import io.github.gwsheridan.stepforward.minecraft.StepAssist;
import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import io.github.gwsheridan.stepforward.minecraft.StepServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

@Mod(StepNetwork.MOD_ID)
public final class StepForwardForge {
    private static final SimpleChannel CHANNEL = ChannelBuilder.named(StepNetwork.Policy.TYPE.id())
        .networkProtocolVersion(1).simpleChannel();

    public StepForwardForge() {
        CHANNEL.messageBuilder(StepNetwork.Policy.class, NetworkDirection.PLAY_TO_CLIENT)
            .codec(StepNetwork.Policy.CODEC)
            .consumerMainThread((policy, context) -> StepAssist.accept(policy))
            .add();
        CHANNEL.build();
        var events = MinecraftForge.EVENT_BUS;
        events.addListener((ServerAboutToStartEvent event) -> StepServer.start(event.getServer()));
        events.addListener((ServerStoppedEvent event) -> StepServer.stop(event.getServer()));
        events.addListener((RegisterCommandsEvent event) ->
            StepServer.registerCommands(event.getDispatcher(), StepForwardForge::send,
                id -> ModList.get().getModContainerById(id).map(mod -> mod.getModInfo().getVersion().toString())));
        events.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                StepServer.sync(player, StepForwardForge::send);
            }
        });
    }

    private static void send(ServerPlayer player, StepNetwork.Policy policy) {
        CHANNEL.send(policy, PacketDistributor.PLAYER.with(player));
    }
}
