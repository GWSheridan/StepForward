package io.github.gwsheridan.stepforward.minecraft.mixin;

import io.github.gwsheridan.stepforward.minecraft.StepPlayer;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.RelativeMovement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class StepTeleportMixin {
    @Shadow
    public ServerPlayer player;

    @Inject(method = "teleport(DDDFFLjava/util/Set;)V", at = @At("HEAD"))
    private void stepforward$discardPositionSample(double x, double y, double z,
                                                   float yaw, float pitch, Set<RelativeMovement> flags,
                                                   CallbackInfo callback) {
        StepPlayer state = (StepPlayer) player;
        state.stepforward$energy().resetMovement();
        state.stepforward$cancelAnalysis(player);
    }
}
