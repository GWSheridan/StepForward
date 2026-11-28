package io.github.gwsheridan.stepforward.fabric;

import io.github.gwsheridan.stepforward.minecraft.StepAssist;
import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class StepForwardFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(StepNetwork.Policy.TYPE,
            (policy, context) -> StepAssist.accept(policy));
    }
}
