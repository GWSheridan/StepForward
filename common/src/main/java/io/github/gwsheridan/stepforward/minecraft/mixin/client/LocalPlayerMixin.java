package io.github.gwsheridan.stepforward.minecraft.mixin.client;

import io.github.gwsheridan.stepforward.minecraft.StepAssist;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
abstract class LocalPlayerMixin {
    @Shadow
    private int autoJumpTime;

    @Inject(method = "updateAutoJump", at = @At("HEAD"), cancellable = true)
    private void stepforward$suppressAutoJump(float dx, float dz, CallbackInfo callback) {
        var policy = StepAssist.activePolicy((LocalPlayer) (Object) this);
        if (policy.enabled() && policy.suppressAutoJump()) {
            autoJumpTime = 0;
            callback.cancel();
        }
    }
}
