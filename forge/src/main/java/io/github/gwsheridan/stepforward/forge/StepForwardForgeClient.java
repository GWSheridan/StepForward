package io.github.gwsheridan.stepforward.forge;

import io.github.gwsheridan.stepforward.minecraft.client.AbilityKeys;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

final class StepForwardForgeClient {
    private StepForwardForgeClient() {}

    static void install(IEventBus events, SimpleChannel channel) {
        events.addListener((RegisterKeyMappingsEvent event) ->
            AbilityKeys.install(event::register, intent -> channel.send(intent, PacketDistributor.SERVER.noArg())));
    }
}
