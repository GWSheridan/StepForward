package io.github.gwsheridan.stepforward.minecraft.mixin.client;

import io.github.gwsheridan.stepforward.minecraft.client.KineticHud;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class GuiMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void stepforward$renderHud(GuiGraphics graphics, DeltaTracker delta, CallbackInfo callback) {
        KineticHud.render(Minecraft.getInstance(), graphics, delta.getGameTimeDeltaPartialTick(false));
    }
}
