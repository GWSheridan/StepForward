package io.github.gwsheridan.stepforward.minecraft.mixin.client;

import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import io.github.gwsheridan.stepforward.minecraft.client.CuePlaytest;
import io.github.gwsheridan.stepforward.minecraft.client.KineticEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = KineticEffects.class, remap = false)
abstract class KineticEffectProbe {
    @Inject(method = "accept", at = @At("HEAD"))
    private static void stepforward$recordCue(StepNetwork.Cue cue, CallbackInfo callback) {
        CuePlaytest.observeCue(cue.effect());
    }
}
