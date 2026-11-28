package io.github.gwsheridan.stepforward.minecraft.mixin;

import io.github.gwsheridan.stepforward.minecraft.AbilityMovement;
import io.github.gwsheridan.stepforward.minecraft.KineticEnergy;
import io.github.gwsheridan.stepforward.minecraft.HudSync;
import io.github.gwsheridan.stepforward.minecraft.MovementAnalysis;
import io.github.gwsheridan.stepforward.minecraft.StepPlayer;
import io.github.gwsheridan.stepforward.movement.CameraStep;
import io.github.gwsheridan.stepforward.movement.MovementMode;
import io.github.gwsheridan.stepforward.movement.StepPolicy;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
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
    @Unique
    private AbilityMovement.State stepforward$abilities;
    @Unique
    private KineticEnergy stepforward$energy;
    @Unique
    private HudSync stepforward$hud;
    @Unique
    private MovementAnalysis stepforward$analysis;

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

    @Override
    public AbilityMovement.State stepforward$abilities() {
        if (stepforward$abilities == null) {
            stepforward$abilities = new AbilityMovement.State();
        }
        return stepforward$abilities;
    }

    @Override
    public KineticEnergy stepforward$energy() {
        if (stepforward$energy == null) {
            stepforward$energy = new KineticEnergy();
        }
        return stepforward$energy;
    }

    @Override
    public HudSync stepforward$hud() {
        if (stepforward$hud == null) {
            stepforward$hud = new HudSync();
        }
        return stepforward$hud;
    }

    @Override
    public MovementAnalysis stepforward$analysis() {
        if (stepforward$analysis == null) {
            stepforward$analysis = new MovementAnalysis();
        }
        return stepforward$analysis;
    }

    @Override
    public void stepforward$cancelAnalysis(ServerPlayer player) {
        if (stepforward$analysis != null) {
            stepforward$analysis.cancel(player);
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void stepforward$tickAbilities(CallbackInfo callback) {
        if ((Object) this instanceof ServerPlayer player) {
            if (stepforward$abilities != null) {
                AbilityMovement.tick(player, stepforward$abilities);
            }
            int generated = stepforward$energy != null || KineticEnergy.policy(player).enabled()
                ? stepforward$energy().tick(player) : 0;
            if (stepforward$analysis != null && stepforward$analysis.recording()) {
                stepforward$analysis.tick(player, generated);
            }
            if (player.server.getTickCount() % 5 == 0) {
                stepforward$hud().publish(player, false);
            }
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void stepforward$readPreference(CompoundTag tag, CallbackInfo callback) {
        CompoundTag data = tag.getCompound("stepforward");
        stepforward$preferredMode(MovementMode.byId(data.getString("mode")).orElse(null));
        if (data.contains("energy_milli")) {
            stepforward$energy().restore(data.getInt("energy_milli"));
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void stepforward$writePreference(CompoundTag tag, CallbackInfo callback) {
        CompoundTag data = tag.getCompound("stepforward");
        data.putInt("version", 2);
        if (stepforward$preferredMode != null) {
            data.putString("mode", stepforward$preferredMode.id());
        } else {
            data.remove("mode");
        }
        if (stepforward$energy != null) {
            data.putInt("energy_milli", stepforward$energy.units());
        }
        tag.put("stepforward", data);
    }
}
