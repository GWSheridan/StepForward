package io.github.gwsheridan.stepforward.minecraft.mixin;

import io.github.gwsheridan.stepforward.config.TechnologySettings.Feature;
import io.github.gwsheridan.stepforward.minecraft.KineticEnergy;
import io.github.gwsheridan.stepforward.minecraft.StepAssist;
import io.github.gwsheridan.stepforward.minecraft.StepAttributes;
import io.github.gwsheridan.stepforward.minecraft.StepHeightAccess;
import io.github.gwsheridan.stepforward.minecraft.StepServer;
import io.github.gwsheridan.stepforward.minecraft.equipment.KineticGear;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin implements StepHeightAccess {
    @Unique
    private StepAttributes stepforward$attributes;
    @Unique
    private boolean stepforward$gearSuppressed;
    @Unique
    private float stepforward$healthBeforeLanding;

    @Override
    public StepAttributes stepforward$stepAttributes() {
        return stepforward$attributes;
    }

    @Inject(method = "causeFallDamage", at = @At("HEAD"))
    private void stepforward$measureLanding(float distance, float multiplier, DamageSource source,
                                            CallbackInfoReturnable<Boolean> callback) {
        if ((Object) this instanceof ServerPlayer player) {
            stepforward$healthBeforeLanding = player.getHealth();
        }
    }

    @Inject(method = "causeFallDamage", at = @At("RETURN"))
    private void stepforward$recoverLanding(float distance, float multiplier, DamageSource source,
                                            CallbackInfoReturnable<Boolean> callback) {
        if (callback.getReturnValueZ() && (Object) this instanceof ServerPlayer player) {
            KineticEnergy.recoverLanding(player, stepforward$healthBeforeLanding - player.getHealth());
        }
    }

    @Inject(method = "maxUpStep", at = @At("HEAD"))
    private void stepforward$prepareStepHeight(CallbackInfoReturnable<Float> callback) {
        stepforward$updateStepHeight();
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void stepforward$reconcileStepHeight(CallbackInfo callback) {
        stepforward$updateStepHeight();
    }

    @Unique
    private void stepforward$updateStepHeight() {
        if ((Object) this instanceof Player player && (player instanceof ServerPlayer || player.isLocalPlayer())) {
            if (player instanceof ServerPlayer serverPlayer) {
                if (!StepServer.technologyEnabled(serverPlayer, Feature.EQUIPMENT)) {
                    KineticGear.suppressBoots(serverPlayer);
                    stepforward$gearSuppressed = true;
                } else if (stepforward$gearSuppressed) {
                    KineticGear.restoreBoots(serverPlayer);
                    stepforward$gearSuppressed = false;
                }
            }
            if (stepforward$attributes == null) {
                stepforward$attributes = new StepAttributes();
            }
            stepforward$attributes.reconcile(player.getAttribute(Attributes.STEP_HEIGHT), StepAssist.activePolicy(player));
        }
    }

    @Inject(method = "maxUpStep", at = @At("RETURN"), cancellable = true)
    private void stepforward$assistHeight(CallbackInfoReturnable<Float> callback) {
        if (stepforward$attributes != null) {
            float base = callback.getReturnValueF();
            float height = stepforward$attributes.effectiveHeight(base);
            if (height != base) {
                callback.setReturnValue(height);
            }
        }
    }
}
