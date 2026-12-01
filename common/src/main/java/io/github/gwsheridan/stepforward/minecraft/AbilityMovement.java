package io.github.gwsheridan.stepforward.minecraft;

import io.github.gwsheridan.stepforward.effects.KineticCue;
import io.github.gwsheridan.stepforward.movement.KineticAbility;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

public final class AbilityMovement {
    private static final ResourceLocation SPRINT_BOOST =
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "sprint_boost");
    private static final double MINIMUM_IMPULSE = 0.0025;

    private AbilityMovement() {}

    public static boolean tryActivate(ServerPlayer player, KineticAbility ability) {
        var settings = StepServer.configuredSettings(player.server).abilities();
        if (!settings.allows(ability, isSharedWorld(player)) || !canMove(player)) {
            return false;
        }
        var rule = settings.rule(ability);
        State state = ((StepPlayer) player).stepforward$abilities();
        boolean aerial = isAirAbility(ability);
        long now = player.server.getTickCount();
        if (now < state.lastRequest + 2 || now < state.readyAt[ability.ordinal()]) {
            return false;
        }
        state.lastRequest = now;
        boolean ground = player.onGround()
            && !player.level().noCollision(player, player.getBoundingBox().move(0.0, -0.0625, 0.0));
        if (ground) {
            state.airborneUse = false;
        }
        if (!hasEquipment(player, rule.requiredItem())) {
            return false;
        }
        if (state.airborneUse && aerial) {
            return false;
        }
        double strength = rule.strength();
        boolean water = player.isInWater();
        boolean solidGround = ground && !water && !player.onClimbable();
        Vec3 forward = Vec3.directionFromRotation(0.0F, player.getYRot());
        Vec3 known = player.getKnownMovement();
        GrapplePull grapple = ability == KineticAbility.GRAPPLE ? GrapplePull.find(player, rule.range(), rule.strength()) : null;
        Vec3 requested = switch (ability) {
            case KINETIC_DASH -> solidGround ? forward.scale(strength) : null;
            case SPRINT_BOOST -> solidGround && player.isSprinting() ? forward.scale(strength) : null;
            case LONG_JUMP -> solidGround ? forward.scale(strength).add(0.0, Math.min(0.65, strength), 0.0) : null;
            case DOUBLE_JUMP -> !ground && !water && !player.onClimbable()
                ? new Vec3(known.x * 0.75, Math.min(0.65, strength), known.z * 0.75) : null;
            case AIR_DASH -> !ground && !water && !player.onClimbable()
                ? forward.scale(strength).add(0.0, Math.min(known.y, 0.0) * 0.25, 0.0) : null;
            case WALL_JUMP -> !ground && !water ? wallJump(player, strength) : null;
            case AQUA_BOOST -> water && !player.isInLava() ? player.getLookAngle().scale(strength) : null;
            case EMERGENCY_BRAKING -> known.lengthSqr() > MINIMUM_IMPULSE
                ? known.scale(1.0 - Math.min(1.0, strength)) : null;
            case GRAPPLE -> grapple == null ? null : grappleImpulse(player, grapple, rule.range());
        };
        if (requested == null) {
            return false;
        }
        boolean braking = ability == KineticAbility.EMERGENCY_BRAKING;
        Vec3 allowed = braking || grapple != null ? requested : clearImpulse(player, requested, rule.range());
        if (!braking && (allowed.lengthSqr() < MINIMUM_IMPULSE || requested.y > 0.0 && allowed.y < requested.y * 0.75)) {
            return false;
        }
        if (!((StepPlayer) player).stepforward$energy().tryPower(player, rule.energyCost(), braking, rule.durationTicks(), aerial)) {
            return false;
        }
        if (state.bound != null && state.bound.ability == KineticAbility.SPRINT_BOOST) {
            player.getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(SPRINT_BOOST);
        }
        if (braking) {
            state.bound = null;
        } else {
            if (ability == KineticAbility.SPRINT_BOOST) {
                player.getAttribute(Attributes.MOVEMENT_SPEED).addOrUpdateTransientModifier(
                    new AttributeModifier(SPRINT_BOOST, strength, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
            if (aerial) {
                state.airborneUse = true;
            }
            state.bound = new Active(ability, player.position(), rule.range(), now + rule.durationTicks(), grapple);
        }
        impulse(player, allowed);
        state.readyAt[ability.ordinal()] = now + rule.cooldownTicks();
        ((StepPlayer) player).stepforward$hud().publish(player, false);
        if (ability == KineticAbility.KINETIC_DASH) {
            Vec3 heading = allowed.normalize();
            Vec3 eye = player.getEyePosition();
            Vec3 target = eye.add(heading.scale(Math.min(rule.range() + 0.75, 4.25)))
                .add(heading.z * 0.5, -0.26, -heading.x * 0.5);
            Vec3 visible = player.level().clip(new ClipContext(eye, target, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player)).getLocation();
            KineticCues.emit(player, KineticCue.DASH, 0, visible.subtract(target.subtract(eye).normalize().scale(0.15)));
        }
        return true;
    }

    public static boolean isSharedWorld(ServerPlayer player) {
        return !player.server.isSingleplayer() || player.server.isPublished();
    }

    public static void tick(ServerPlayer player, State state) {
        if (player.onGround() || player.isInWater()) {
            state.airborneUse = false;
        }
        Active active = state.bound;
        if (active == null) {
            return;
        }
        var settings = StepServer.configuredSettings(player.server).abilities();
        boolean outOfRange = active.start.distanceToSqr(player.position()) >= active.range * active.range;
        boolean sprintEnded = active.ability == KineticAbility.SPRINT_BOOST && !player.isSprinting();
        if (player.server.getTickCount() >= active.expiresAt || outOfRange || sprintEnded
            || !canMove(player) || !settings.allows(active.ability, isSharedWorld(player))) {
            if (outOfRange && canMove(player)) {
                Vec3 current = player.getKnownMovement();
                Vec3 bound = current.horizontalDistanceSqr() > 0.09 ? current.multiply(0.35, 1.0, 0.35) : current;
                impulse(player, bound);
            }
            player.getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(SPRINT_BOOST);
            state.bound = null;
        } else if (active.grapple != null) {
            Vec3 pull = grappleImpulse(player, active.grapple, active.range);
            if (pull == null) {
                state.bound = null;
            } else {
                impulse(player, pull);
            }
        }
    }

    private static Vec3 grappleImpulse(ServerPlayer player, GrapplePull grapple, double range) {
        Vec3 requested = grapple.requested(player);
        if (requested == null) {
            return null;
        }
        Vec3 clear = clearImpulse(player, requested, range);
        return clear.lengthSqr() >= MINIMUM_IMPULSE && clear.dot(requested) >= requested.lengthSqr() * 0.75
            ? clear : null;
    }

    private static boolean canMove(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isSleeping() && !player.isPassenger()
            && !player.getAbilities().flying && !player.isFallFlying() && !player.isInLava();
    }

    private static boolean isAirAbility(KineticAbility ability) {
        return ability == KineticAbility.AIR_DASH || ability == KineticAbility.DOUBLE_JUMP
            || ability == KineticAbility.WALL_JUMP;
    }

    private static boolean hasEquipment(ServerPlayer player, String id) {
        if (id.isEmpty()) {
            return true;
        }
        var item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id));
        if (item.isEmpty()) {
            return false;
        }
        for (var stack : player.getAllSlots()) {
            if (stack.is(item.get())) {
                return true;
            }
        }
        return false;
    }

    private static Vec3 wallJump(ServerPlayer player, double strength) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            Vec3 towards = new Vec3(direction.getStepX() * 0.24, 0.0, direction.getStepZ() * 0.24);
            Vec3 clipped = Entity.collideBoundingBox(player, towards, player.getBoundingBox(), player.level(), List.of());
            if (clipped.horizontalDistanceSqr() + 1.0E-5 < towards.horizontalDistanceSqr()) {
                return towards.normalize().scale(-strength).add(0.0, Math.min(0.65, strength), 0.0);
            }
        }
        return null;
    }

    private static Vec3 clearImpulse(ServerPlayer player, Vec3 requested, double range) {
        double lookAhead = Math.min(2.0, range / requested.length());
        Vec3 path = requested.scale(lookAhead);
        var box = player.getBoundingBox();
        Vec3 allowed = Entity.collideBoundingBox(player, path, box, player.level(),
            player.level().getEntityCollisions(player, box.expandTowards(path)));
        return allowed.scale(1.0 / Math.max(1.0, lookAhead));
    }

    private static void impulse(ServerPlayer player, Vec3 velocity) {
        player.setDeltaMovement(Mth.clamp(velocity.x, -1.5, 1.5), Mth.clamp(velocity.y, -0.8, 0.8),
            Mth.clamp(velocity.z, -1.5, 1.5));
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
    }

    public static final class State {
        private final long[] readyAt = new long[KineticAbility.values().length];
        private long lastRequest = -2;
        private boolean airborneUse;
        private Active bound;

        int cooldownTicks(KineticAbility ability, long now) {
            return (int) Math.max(0L, readyAt[ability.ordinal()] - now);
        }
    }

    private record Active(KineticAbility ability, Vec3 start, double range, long expiresAt, GrapplePull grapple) {}
}
