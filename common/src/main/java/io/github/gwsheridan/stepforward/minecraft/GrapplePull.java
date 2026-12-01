package io.github.gwsheridan.stepforward.minecraft;

import io.github.gwsheridan.stepforward.config.TechnologySettings.Feature;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

record GrapplePull(BlockPos block, Direction face, Vec3 point, float strength) {
    private static final double STOP_DISTANCE = 0.45;
    private static final double FACE_CLEARANCE = 0.75;

    static GrapplePull find(ServerPlayer player, float range, float strength) {
        if (!canPull(player)) {
            return null;
        }
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = trace(player, eye, eye.add(player.getLookAngle().scale(range)));
        if (hit == null || !player.level().getWorldBorder().isWithinBounds(hit.getBlockPos())) {
            return null;
        }
        return new GrapplePull(hit.getBlockPos().immutable(), hit.getDirection(), hit.getLocation(), strength);
    }

    Vec3 requested(ServerPlayer player) {
        if (!canPull(player)) {
            return null;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 normal = Vec3.atLowerCornerOf(face.getNormal());
        Vec3 towards = point.add(normal.scale(FACE_CLEARANCE)).subtract(eye);
        double distance = towards.length();
        if (distance <= STOP_DISTANCE || towards.dot(normal) >= 0.0) {
            return null;
        }
        BlockHitResult visible = trace(player, eye, point.subtract(normal.scale(0.03)));
        if (visible == null || !visible.getBlockPos().equals(block) || visible.getDirection() != face) {
            return null;
        }
        return towards.scale(Math.min(strength / distance, 0.55));
    }

    private static boolean canPull(ServerPlayer player) {
        var module = BuiltInRegistries.ITEM.get(StepEquipment.GRAPPLING_MODULE);
        return !player.isShiftKeyDown() && !player.isInWater() && !player.onClimbable()
            && (player.getMainHandItem().is(module) || player.getOffhandItem().is(module))
            && StepServer.technologyEnabled(player, Feature.EQUIPMENT);
    }

    private static BlockHitResult trace(ServerPlayer player, Vec3 from, Vec3 to) {
        var level = player.level();
        if (!level.hasChunksAt(BlockPos.containing(from), BlockPos.containing(to))) {
            return null;
        }
        var hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK
            && level.getBlockState(hit.getBlockPos()).isFaceSturdy(level, hit.getBlockPos(), hit.getDirection())
            ? hit : null;
    }
}
