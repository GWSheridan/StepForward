package io.github.gwsheridan.stepforward.neoforge;

import io.github.gwsheridan.stepforward.minecraft.client.AbilityKeys;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

final class StepForwardNeoForgeClient {
    private StepForwardNeoForgeClient() {}

    static void install(IEventBus events) {
        events.addListener((RegisterKeyMappingsEvent event) ->
            AbilityKeys.install(event::register, PacketDistributor::sendToServer));
    }
}
