package io.github.gwsheridan.stepforward.minecraft.mixin;

import io.github.gwsheridan.stepforward.minecraft.StepPlayer;
import io.github.gwsheridan.stepforward.movement.CameraStep;
import io.github.gwsheridan.stepforward.movement.MovementMode;
import io.github.gwsheridan.stepforward.movement.StepPolicy;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
abstract class PlayerMixin implements StepPlayer {
    @Unique
    private MovementMode stepforward$preferredMode;
    @Unique
    private StepPolicy stepforward$lastPolicy;
    @Unique
    private StepPolicy stepforward$effectivePolicy;
    @Unique
    private CameraStep stepforward$camera;

    @Override
    public MovementMode stepforward$preferredMode() {
        return stepforward$preferredMode;
    }

    @Override
    public void stepforward$preferredMode(MovementMode mode) {
        stepforward$preferredMode = mode;
        stepforward$lastPolicy = null;
    }

    @Override
    public StepPolicy stepforward$resolvePolicy(StepPolicy configured) {
        if (stepforward$lastPolicy != configured) {
            stepforward$effectivePolicy = configured.forPreference(stepforward$preferredMode);
            stepforward$lastPolicy = configured;
        }
        return stepforward$effectivePolicy;
    }

    @Override
    public CameraStep stepforward$camera() {
        if (stepforward$camera == null) {
            stepforward$camera = new CameraStep();
        }
        return stepforward$camera;
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void stepforward$readPreference(CompoundTag tag, CallbackInfo callback) {
        CompoundTag data = tag.getCompound("stepforward");
        stepforward$preferredMode(MovementMode.byId(data.getString("mode")).orElse(null));
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void stepforward$writePreference(CompoundTag tag, CallbackInfo callback) {
        CompoundTag data = tag.getCompound("stepforward");
        data.putInt("version", 1);
        if (stepforward$preferredMode != null) {
            data.putString("mode", stepforward$preferredMode.id());
        } else {
            data.remove("mode");
        }
        tag.put("stepforward", data);
    }
}
