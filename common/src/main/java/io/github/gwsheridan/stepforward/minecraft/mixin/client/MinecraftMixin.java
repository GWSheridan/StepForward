package io.github.gwsheridan.stepforward.minecraft.mixin.client;

import io.github.gwsheridan.stepforward.minecraft.client.AbilityKeys;
import io.github.gwsheridan.stepforward.minecraft.client.EquippedCoreKeys;
import io.github.gwsheridan.stepforward.minecraft.client.KineticHud;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void stepforward$clientTick(CallbackInfo callback) {
        var game = (Minecraft) (Object) this;
        AbilityKeys.clientTick(game);
        EquippedCoreKeys.clientTick(game);
        KineticHud.tick(game);
    }
}
