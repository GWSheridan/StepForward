package io.github.gwsheridan.stepforward.minecraft.mixin;

import io.github.gwsheridan.stepforward.minecraft.StepAssist;
import io.github.gwsheridan.stepforward.minecraft.StepHeightAccess;
import io.github.gwsheridan.stepforward.minecraft.StepPlayer;
import io.github.gwsheridan.stepforward.movement.StepPolicy;
import net.minecraft.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
abstract class EntityMixin {
    @Unique
    private static final double stepforward$STEP_EPSILON = 1.0E-5;
    @Unique
    private static final Vec3 stepforward$SUPPORT_PROBE = new Vec3(0.0, -0.0625, 0.0);

    @Inject(method = "collide", at = @At("RETURN"), cancellable = true)
    private void stepforward$verifyStep(Vec3 movement, CallbackInfoReturnable<Vec3> callback) {
        Vec3 resolved = callback.getReturnValue();
        if (movement.y > 0.0 || resolved.y <= stepforward$STEP_EPSILON
            || resolved.horizontalDistanceSqr() <= stepforward$STEP_EPSILON * stepforward$STEP_EPSILON
            || !((Object) this instanceof Player player)) {
            return;
        }
        StepPolicy policy = StepAssist.activePolicy(player);
        if (!policy.enabled()) {
            return;
        }

        var attributes = ((StepHeightAccess) player).stepforward$stepAttributes();
        float external = attributes == null ? StepPolicy.VANILLA_HEIGHT : attributes.externalHeight();
        // Check landing support for height that Step Forward adds to the collision search.
        if (policy.requiresSupport() && resolved.y > Math.max(StepPolicy.VANILLA_HEIGHT, external) + stepforward$STEP_EPSILON) {
            AABB start = player.getBoundingBox();
            AABB landing = start.move(resolved);
            Vec3 probe = Entity.collideBoundingBox(player, stepforward$SUPPORT_PROBE, landing, player.level(),
                player.level().getEntityCollisions(player, landing.expandTowards(stepforward$SUPPORT_PROBE)));
            if (probe.y == stepforward$SUPPORT_PROBE.y) {
                callback.setReturnValue(Entity.collideBoundingBox(player, movement, start, player.level(),
                    player.level().getEntityCollisions(player, start.expandTowards(movement))));
                return;
            }
        }
        if (player.isLocalPlayer()) {
            ((StepPlayer) player).stepforward$camera().add(resolved.y, Util.getMillis());
        }
    }
}
