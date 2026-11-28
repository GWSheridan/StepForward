package io.github.gwsheridan.stepforward.minecraft.mixin.client;

import com.mojang.logging.LogUtils;
import io.github.gwsheridan.stepforward.config.StepConfig;
import io.github.gwsheridan.stepforward.minecraft.StepAssist;
import io.github.gwsheridan.stepforward.minecraft.StepPlayer;
import java.io.IOException;
import java.nio.file.Path;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class CameraMixin {
    @Unique
    private static final StepConfig.Visual stepforward$VISUALS = stepforward$loadVisuals();

    @Shadow
    private Vec3 position;

    @Shadow
    protected abstract void setPosition(Vec3 position);

    @Inject(method = "setup", at = @At("RETURN"))
    private void stepforward$smoothCamera(BlockGetter level, Entity entity, boolean detached,
                                           boolean mirrored, float partialTick, CallbackInfo callback) {
        if (detached || !stepforward$VISUALS.cameraEnabled() || !(entity instanceof LocalPlayer player)) {
            return;
        }
        var camera = ((StepPlayer) player).stepforward$camera();
        if (!StepAssist.activePolicy(player).enabled()) {
            camera.clear();
            return;
        }
        long now = Util.getMillis();
        if (!camera.active(now)) {
            return;
        }
        double verticalInterpolation = player.getY() - Mth.lerp(partialTick, player.yo, player.getY());
        Vec3 next = position.add(0.0, verticalInterpolation + camera.offset(now), 0.0);
        var collision = level.clip(new ClipContext(position, next, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, entity));
        if (collision.getType() == HitResult.Type.MISS) {
            setPosition(next);
        }
    }

    @Unique
    private static StepConfig.Visual stepforward$loadVisuals() {
        Path file = Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("stepforward-client.properties");
        try {
            return StepConfig.client(file);
        } catch (IOException | IllegalArgumentException exception) {
            LogUtils.getLogger().warn("Unable to load {}. Using the default camera settings.", file, exception);
            return StepConfig.Visual.DEFAULT;
        }
    }
}
