package io.github.gwsheridan.stepforward.minecraft.mixin.client;

import io.github.gwsheridan.stepforward.minecraft.StepAssist;
import io.github.gwsheridan.stepforward.minecraft.StepPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
    @Inject(method = "close", at = @At("HEAD"))
    private void stepforward$clearPolicy(CallbackInfo callback) {
        StepAssist.disconnect();
    }

    @Inject(method = "handleMovePlayer", at = @At("TAIL"))
    private void stepforward$clearReconciledStep(ClientboundPlayerPositionPacket packet, CallbackInfo callback) {
        if (Minecraft.getInstance().player instanceof StepPlayer player) {
            player.stepforward$camera().clear();
        }
    }
}
