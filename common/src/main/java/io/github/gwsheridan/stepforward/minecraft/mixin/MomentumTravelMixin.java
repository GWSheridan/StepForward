package io.github.gwsheridan.stepforward.minecraft.mixin;

import io.github.gwsheridan.stepforward.minecraft.StepAssist;
import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import io.github.gwsheridan.stepforward.movement.MomentumProfile;
import io.github.gwsheridan.stepforward.movement.MomentumState;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
abstract class MomentumTravelMixin {
    @Unique
    private static final TagKey<Block> stepforward$LOW_TRACTION =
        TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "low_traction"));
    @Unique
    private static final TagKey<Block> stepforward$SOFT_SURFACES =
        TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "soft_surfaces"));
    @Unique
    private static final TagKey<Block> stepforward$HIGH_TRACTION =
        TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "high_traction"));
    @Unique
    private MomentumState stepforward$momentum;

    @ModifyVariable(method = "travel", at = @At("HEAD"), argsOnly = true)
    private Vec3 stepforward$adjustMovementInput(Vec3 input) {
        if (!((Object) this instanceof Player player) || !player.isControlledByLocalInstance()) {
            return input;
        }
        MomentumProfile profile = StepAssist.momentumPolicy(player);
        if (!profile.enabled() || !player.isAlive() || player.isPassenger() || player.isSleeping()
            || player.isSpectator() || player.getAbilities().flying || player.isFallFlying() || player.isShiftKeyDown()) {
            stepforward$momentum = null;
            return input;
        }
        if (stepforward$momentum == null) {
            stepforward$momentum = new MomentumState();
        } else if (player.distanceToSqr(player.xo, player.yo, player.zo) > 4.0) {
            stepforward$momentum.reset();
        }
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        Vec3 worldInput = input.yRot(-yaw);
        double grip = stepforward$grip(player, profile) * (player.isSprinting() ? profile.sprintGrip() : 1.0);
        var adjusted = stepforward$momentum.adjust(
            new MomentumState.Vector(worldInput.x, worldInput.z), profile, grip, player.onGround());
        return new Vec3(adjusted.x(), input.y, adjusted.z()).yRot(yaw);
    }

    @Unique
    private static double stepforward$grip(Player player, MomentumProfile profile) {
        if (player.isInWater()) {
            return profile.swimControl();
        }
        if (player.onClimbable()) {
            return profile.climbControl();
        }
        if (!player.onGround()) {
            return profile.airControl();
        }
        var surface = player.level().getBlockState(player.getBlockPosBelowThatAffectsMyMovement());
        if (surface.is(stepforward$LOW_TRACTION)) {
            return 0.45;
        }
        if (surface.is(stepforward$SOFT_SURFACES)) {
            return 0.7;
        }
        return surface.is(stepforward$HIGH_TRACTION) ? 1.35 : 1.0;
    }
}
