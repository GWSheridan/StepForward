package io.github.gwsheridan.stepforward.minecraft.mixin;

import io.github.gwsheridan.stepforward.minecraft.KineticEnergy;
import io.github.gwsheridan.stepforward.minecraft.StepPlayer;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
    @Inject(method = "restoreFrom", at = @At("TAIL"))
    private void stepforward$copyPreference(ServerPlayer previous, boolean keepEverything, CallbackInfo callback) {
        var source = (StepPlayer) previous;
        var destination = (StepPlayer) this;
        destination.stepforward$preferredMode(source.stepforward$preferredMode());
        var energyPolicy = KineticEnergy.policy(previous);
        float retention = keepEverything || !energyPolicy.enabled() ? 1.0F : energyPolicy.deathRetention();
        destination.stepforward$energy().restore(Math.round(source.stepforward$energy().units() * retention));
    }
}
