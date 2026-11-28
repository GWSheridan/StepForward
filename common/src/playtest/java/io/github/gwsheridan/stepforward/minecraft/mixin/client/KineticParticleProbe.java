package io.github.gwsheridan.stepforward.minecraft.mixin.client;

import io.github.gwsheridan.stepforward.minecraft.client.CuePlaytest;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleEngine.class)
abstract class KineticParticleProbe {
    @Inject(method = "add(Lnet/minecraft/client/particle/Particle;)V", at = @At("TAIL"))
    private void stepforward$recordParticle(Particle particle, CallbackInfo callback) {
        CuePlaytest.observeParticle(particle);
    }
}
